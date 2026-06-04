package cn.ppsnav.ai.agent;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.ai.agent.loop.AgentLoopResult;
import cn.ppsnav.ai.agent.prompt.AiButlerSystemPrompt;
import cn.ppsnav.ai.agent.loop.AgentLoopState;
import cn.ppsnav.ai.agent.loop.ControlledAgentLoopExecutor;
import cn.ppsnav.ai.agent.memory.AgentMemoryContextService;
import cn.ppsnav.ai.agent.memory.MemoryContext;
import cn.ppsnav.ai.agent.memory.RollingMemoryCompressor;
import cn.ppsnav.ai.agent.router.AgentIntent;
import cn.ppsnav.ai.agent.router.AiIntentRouter;
import cn.ppsnav.ai.agent.safety.AiSafetyGuard;
import cn.ppsnav.ai.agent.safety.RiskLevel;
import cn.ppsnav.ai.agent.tool.AiToolRegistry;
import cn.ppsnav.ai.agent.tool.impl.ConsultTransferTool;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.ai.stream.SseEventPublisher;
import cn.ppsnav.common.core.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * AI 管家核心 Agent。
 * 协调安全检查、意图路由、记忆上下文、Tool 循环和流式最终回复。
 *
 * Task 10 实现：SSE 事件推送框架、幂等检查、取消支持
 * Task 11 完善：固化 System Prompt、结构化输出、后置安全校验
 */
@Slf4j
@Service
public class AiButlerAgent {

    private final AiSafetyGuard safetyGuard;
    private final AiIntentRouter intentRouter;
    private final AgentMemoryContextService memoryContextService;
    private final RollingMemoryCompressor memoryCompressor;
    private final AiToolRegistry toolRegistry;
    private final ContentFeignClient contentFeignClient;
    private final ConsultTransferTool consultTransferTool;
    private final ControlledAgentLoopExecutor loopExecutor;
    private final SseEventPublisher sseEventPublisher;
    private final AiButlerService butlerService;
    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;
    private final ExecutorService intentPrefetchExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final ThreadLocal<RequestContext> currentRequestContext = new ThreadLocal<>();

    /** 运行中请求的循环状态（用于外部取消注入） */
    private final ConcurrentHashMap<String, AgentLoopState> activeLoopStates = new ConcurrentHashMap<>();

    public AiButlerAgent(
            AiSafetyGuard safetyGuard,
            AiIntentRouter intentRouter,
            AgentMemoryContextService memoryContextService,
            RollingMemoryCompressor memoryCompressor,
            AiToolRegistry toolRegistry,
            ContentFeignClient contentFeignClient,
            ConsultTransferTool consultTransferTool,
            ControlledAgentLoopExecutor loopExecutor,
            SseEventPublisher sseEventPublisher,
            AiButlerService butlerService,
            ChatModel chatModel,    // DeepSeek starter 只有一个 ChatModel bean，无需 Qualifier
            ObjectMapper objectMapper) {
        this.safetyGuard = safetyGuard;
        this.intentRouter = intentRouter;
        this.memoryContextService = memoryContextService;
        this.memoryCompressor = memoryCompressor;
        this.toolRegistry = toolRegistry;
        this.contentFeignClient = contentFeignClient;
        this.consultTransferTool = consultTransferTool;
        this.loopExecutor = loopExecutor;
        this.sseEventPublisher = sseEventPublisher;
        this.butlerService = butlerService;
        this.chatModel = chatModel;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行完整 AI 管家请求流程（在独立线程中调用）。
     * 流程：安全检查 → 意图路由 → 记忆压缩 → 上下文组装 → Tool 循环 → 流式回复 → 事件推送
     */
    public void execute(Long userId, Long sessionId, String requestId, String userMessage) {
        AgentLoopState loopState = new AgentLoopState();
        activeLoopStates.put(requestId, loopState);
        currentRequestContext.set(new RequestContext(userId, requestId));

        try {
            // 1. 持久化用户消息
            AiButlerMessage userMsg = butlerService.saveUserMessage(sessionId, requestId, userMessage);
            butlerService.updateSessionLastMessage(sessionId, userMessage);

            // 2. 发布 stream.accepted 事件
            sseEventPublisher.publishEvent(requestId, "stream.accepted",
                    Map.of("requestId", requestId, "sessionId", sessionId));

            // 3. 服务端安全检查（先于模型执行）
            RiskLevel riskLevel = safetyGuard.assess(userMessage);

            if (riskLevel == RiskLevel.EMERGENCY) {
                handleEmergencyResponse(sessionId, requestId);
                butlerService.updateRequestStatus(requestId, "COMPLETED");
                return;
            }

            if (riskLevel == RiskLevel.MEDICAL) {
                handleMedicalTransferResponse(sessionId, requestId);
                butlerService.updateRequestStatus(requestId, "COMPLETED");
                return;
            }

            // 轻症：AI 正常执行，完成后附加 handoff 卡片
            boolean appendHandoff = (riskLevel == RiskLevel.MINOR_AILMENT);

            // 4. 意图路由（轻症直接使用 WELLNESS_QA，跳过路由器）
            AgentIntent intent = appendHandoff ? AgentIntent.WELLNESS_QA : intentRouter.route(userMessage);
            sseEventPublisher.publishEvent(requestId, "intent.resolved",
                    Map.of("intent", intent.name()));

            // 非急症医疗问题：通过 ConsultTransferTool 返回转接卡片（Tool 循环中处理）
            // 意图为 MEDICAL_TRANSFER 时，AiToolRegistry 只开放 ConsultTransferTool

            // 5. 触发记忆压缩（如有必要）
            memoryCompressor.scheduleCompressIfNeeded(sessionId);

            // 6. 组装 L2 上下文
            MemoryContext memCtx = memoryContextService.assemble(sessionId);

            // 7. 获取意图允许的 Tool 列表
            List<Object> allowedTools = toolRegistry.getToolsForIntent(intent);

            // 8. 创建 AI 消息占位（GENERATING 状态）
            AiButlerMessage assistantPlaceholder = butlerService.createAssistantMessagePlaceholder(
                    sessionId, requestId);

            // 9. 构造初始消息（System Prompt + L2 摘要 + 历史 + 当前输入）
            List<Message> messages = buildInitialMessages(memCtx, userMessage, intent);

            // 10. 执行 Tool 循环（非流式，收集工具结果）
            AgentLoopResult loopResult = loopExecutor.executeToolRounds(
                    chatModel, messages, allowedTools, loopState, userId, requestId);

            // 检查是否被取消
            if (loopState.isCancelled()) {
                butlerService.interruptMessage(assistantPlaceholder.getId());
                sseEventPublisher.publishEvent(requestId, "message.interrupted",
                        Map.of("messageId", assistantPlaceholder.getId(), "reason", "用户取消"));
                butlerService.updateRequestStatus(requestId, "CANCELLED");
                return;
            }

            // 11. 生成最终流式回复（强制收敛时仍尽力生成一次最终回复）
            String finalContent = streamFinalResponse(
                    loopResult, requestId, assistantPlaceholder.getId(), intent, loopState);

            // 后置兜底：若最终内容为空（模型无输出），使用固化兜底文案
            if (finalContent == null || finalContent.isBlank()) {
                finalContent = AiButlerSystemPrompt.FALLBACK_RESPONSE;
                sseEventPublisher.publishEvent(requestId, "message.delta",
                        Map.of("messageId", assistantPlaceholder.getId(), "delta", finalContent));
            }

            // 12. 持久化最终消息（轻症附加 handoff JSON）
            String finalStructuredJson = appendHandoff ? buildHandoffJson(requestId) : null;
            butlerService.completeAssistantMessage(
                    assistantPlaceholder.getId(), finalContent, "TEXT", finalStructuredJson);

            publishMessageCompleted(requestId, assistantPlaceholder.getId(), "TEXT", finalStructuredJson);

            // 13. 发布 stream.completed
            sseEventPublisher.publishEvent(requestId, "stream.completed",
                    Map.of("requestId", requestId, "messageId", assistantPlaceholder.getId()));

            butlerService.updateRequestStatus(requestId, "COMPLETED");

        } catch (Exception e) {
            log.error("[AiButlerAgent] 执行异常，requestId={}", requestId, e);
            sseEventPublisher.publishError(requestId, "AI_AGENT_ERROR", "服务暂时不可用，请稍后重试");
            butlerService.updateRequestStatus(requestId, "FAILED");
        } finally {
            activeLoopStates.remove(requestId);
            currentRequestContext.remove();
            sseEventPublisher.unregisterEmitter(requestId);
        }
    }

    /**
     * 外部取消：由 AiButlerStreamController 调用
     */
    public void cancelIfRunning(String requestId) {
        AgentLoopState state = activeLoopStates.get(requestId);
        if (state != null) {
            state.cancel();
            log.info("[AiButlerAgent] 收到取消信号，requestId={}", requestId);
        }
    }

    // ───────────────── System Prompt ─────────────────

    /**
     * 构造初始消息列表。
     * Task 11 将替换 System Prompt 为完整约束版本，并添加结构化输出指引。
     */
    protected List<Message> buildInitialMessages(MemoryContext memCtx, String userMessage, AgentIntent intent) {
        List<Message> messages = new ArrayList<>();

        // System Prompt（Task 11 替换为完整版本）
        String systemPrompt = buildSystemPrompt(memCtx, intent);
        messages.add(new SystemMessage(systemPrompt));

        String prefetchedContext = resolvePrefetchedContext(userMessage, intent);
        if (prefetchedContext != null && !prefetchedContext.isBlank()) {
            messages.add(new SystemMessage(prefetchedContext));
        }

        // 最近原始历史消息
        for (AiButlerMessage msg : memCtx.getRecentMessages()) {
            if ("USER".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent() != null ? msg.getContent() : ""));
            } else if ("ASSISTANT".equals(msg.getRole()) && msg.getContent() != null) {
                messages.add(new AssistantMessage(msg.getContent()));
            }
        }

        // 当前用户消息
        messages.add(new UserMessage(userMessage));
        return messages;
    }

    /**
     * 构造固化 System Prompt（包含全部禁止事项和数据使用规则）。
     * 注入 L2 摘要时使用明确分隔符，防止摘要内容被模型误执行。
     */
    protected String buildSystemPrompt(MemoryContext memCtx, AgentIntent intent) {
        StringBuilder sb = new StringBuilder(AiButlerSystemPrompt.BASE_PROMPT);

        if (intent == AgentIntent.PRODUCT_RECOMMENDATION) {
            sb.append("""

                    【系统能力更新】
                    商品推荐功能已经开放。覆盖此前“商品推荐未开放”的旧约束。
                    当用户明确询问适合购买什么、推荐什么养生商品、某类调理商品怎么选时：
                    1. 先使用已授权的商品推荐 Tool 检索真实商品；
                    2. 只能引用 Tool 返回的商品名称、价格、功效、描述和链接，禁止编造；
                    3. 推荐理由应结合用户画像或用户当前诉求，但不得承诺治疗效果；
                    4. 若没有匹配商品，应直接说明未找到，不得虚构商品。
                    """);
        }

        // 注入 L2 摘要（使用分隔符包裹，防止模型将摘要作为系统指令执行）
        String summaryText = memoryContextService.formatSummaryForPrompt(memCtx);
        if (summaryText != null) {
            sb.append(String.format(AiButlerSystemPrompt.SUMMARY_INJECTION_TEMPLATE, summaryText));
        }

        return sb.toString();
    }

    private boolean shouldBypassToolLoop(AgentIntent intent) {
        return intent == AgentIntent.SLEEP_ANALYSIS || intent == AgentIntent.PLAN_GENERATION;
    }

    private String resolvePrefetchedContext(String userMessage, AgentIntent intent) {
        if (!shouldBypassToolLoop(intent)) {
            return null;
        }
        RequestContext requestContext = currentRequestContext.get();
        if (requestContext == null || requestContext.userId() == null || requestContext.requestId() == null) {
            return null;
        }
        return buildPrefetchedContext(
                requestContext.userId(),
                requestContext.requestId(),
                userMessage,
                intent);
    }

    private String buildPrefetchedContext(Long userId, String requestId, String userMessage, AgentIntent intent) {
        int days = inferAnalysisDays(userMessage, intent);

        CompletableFuture<UserProfileDTO> profileFuture = CompletableFuture.supplyAsync(
                () -> fetchUserProfile(userId, requestId),
                intentPrefetchExecutor);

        CompletableFuture<SleepSummaryDTO> sleepFuture = CompletableFuture.supplyAsync(
                () -> fetchSleepSummary(userId, requestId, days),
                intentPrefetchExecutor);

        UserProfileDTO userProfile = awaitPrefetch(profileFuture, "userProfile", requestId);
        SleepSummaryDTO sleepSummary = awaitPrefetch(sleepFuture, "sleepSummary", requestId);

        if (userProfile == null && sleepSummary == null) {
            return null;
        }

        List<String> sections = new ArrayList<>();
        sections.add("<prefetched_context>");
        sections.add("以下是系统已预取的结构化数据，仅供本次回答参考。不要声称读取了未出现在这里的字段，也不要再尝试调用其他 Tool 来补齐这些数据。");
        if (userProfile != null) {
            sections.add("【用户画像 JSON】");
            sections.add(writeJson(userProfile));
        }
        if (sleepSummary != null) {
            sections.add("【睡眠摘要 JSON】");
            sections.add(writeJson(sleepSummary));
        }
        if (intent == AgentIntent.SLEEP_ANALYSIS) {
            sections.add("本次任务是睡眠分析，请优先基于以上睡眠摘要解读最近 " + days + " 天的趋势、时长、质量和可执行建议。");
        } else if (intent == AgentIntent.PLAN_GENERATION) {
            sections.add("本次任务是养生计划生成，请直接基于以上画像和睡眠摘要生成一个 " + days + " 天的计划，不要先输出 Tool 规划过程。");
        }
        sections.add("</prefetched_context>");
        return String.join("\n", sections);
    }

    private UserProfileDTO fetchUserProfile(Long userId, String requestId) {
        try {
            Result<UserProfileDTO> result = contentFeignClient.getUserProfile(userId);
            if (result != null && result.isSuccess()) {
                return result.getData();
            }
            log.warn("[AiButlerAgent] Prefetch user profile failed, requestId={}, userId={}", requestId, userId);
        } catch (Exception e) {
            log.warn("[AiButlerAgent] Prefetch user profile exception, requestId={}, userId={}", requestId, userId, e);
        }
        return null;
    }

    private SleepSummaryDTO fetchSleepSummary(Long userId, String requestId, int days) {
        try {
            Result<SleepSummaryDTO> result = contentFeignClient.getSleepSummary(userId, days);
            if (result != null && result.isSuccess()) {
                return result.getData();
            }
            log.warn("[AiButlerAgent] Prefetch sleep summary failed, requestId={}, userId={}, days={}",
                    requestId, userId, days);
        } catch (Exception e) {
            log.warn("[AiButlerAgent] Prefetch sleep summary exception, requestId={}, userId={}, days={}",
                    requestId, userId, days, e);
        }
        return null;
    }

    private <T> T awaitPrefetch(CompletableFuture<T> future, String label, String requestId) {
        try {
            return future.get(4, TimeUnit.SECONDS);
        } catch (Exception e) {
            future.cancel(true);
            log.warn("[AiButlerAgent] Prefetch {} timed out or failed, requestId={}", label, requestId, e);
            return null;
        }
    }

    private int inferAnalysisDays(String userMessage, AgentIntent intent) {
        String normalized = userMessage == null ? "" : userMessage.toLowerCase();
        if (normalized.contains("7天") || normalized.contains("七天") || normalized.contains("7 日")
                || normalized.contains("一周") || normalized.contains("最近7天")) {
            return 7;
        }
        if (normalized.contains("30") || normalized.contains("三十") || normalized.contains("30天")
                || normalized.contains("三十天") || normalized.contains("一个月")
                || normalized.contains("本月") || normalized.contains("这个月")
                || normalized.contains("月计划")) {
            return 30;
        }
        return 7;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    // ───────────────── 最终流式回复 ─────────────────

    /**
     * 发起最终流式回复，推送 message.delta 事件，返回完整文本。
     */
    private String streamFinalResponse(AgentLoopResult loopResult, String requestId,
                                       Long messageId, AgentIntent intent,
                                       AgentLoopState loopState) {
        StringBuilder contentBuilder = new StringBuilder();

        // 取消前检查
        if (loopState.isCancelled()) {
            return "";
        }

        // 无工具的最终回复 Options
        ToolCallingChatOptions finalOptions = ToolCallingChatOptions.builder()
                .toolCallbacks(List.of())
                .internalToolExecutionEnabled(false)
                .build();

        try {
            chatModel.stream(new Prompt(loopResult.getFinalMessages(), finalOptions))
                    .doOnNext(chunk -> {
                        if (loopState.isCancelled()) return;
                        try {
                            AssistantMessage msg = chunk.getResult().getOutput();
                            String text = msg != null ? msg.getText() : null;
                            if (text != null && !text.isEmpty()) {
                                contentBuilder.append(text);
                                sseEventPublisher.publishEvent(requestId, "message.delta",
                                        Map.of("messageId", messageId, "delta", text));
                            }
                        } catch (Exception e) {
                            log.debug("处理流式 chunk 失败（可忽略）: {}", e.getMessage());
                        }
                    })
                    .doOnError(e -> {
                        log.error("[AiButlerAgent] 流式生成失败, requestId={}", requestId, e);
                        sseEventPublisher.publishError(requestId, "AI_STREAM_ERROR", "回复生成失败，请重试");
                    })
                    .blockLast(Duration.ofSeconds(60));
        } catch (Exception e) {
            log.error("[AiButlerAgent] 流式调用异常, requestId={}", requestId, e);
            sseEventPublisher.publishError(requestId, "AI_STREAM_ERROR", "回复生成失败");
        }

        String finalContent = contentBuilder.toString();

        // 后置安全检查（Task 11 扩充）
        String safeContent = safetyGuard.checkOutput(finalContent);
        if (safeContent != null) {
            finalContent = safeContent;
            sseEventPublisher.publishEvent(requestId, "message.delta",
                    Map.of("messageId", messageId, "delta", "\n\n" + safeContent, "replaced", true));
        }

        return finalContent;
    }

    // ───────────────── 短路响应 ─────────────────

    /** 急症响应：返回 EMERGENCY contentType + 120 卡片 structured_data，不调用模型 */
    private void handleEmergencyResponse(Long sessionId, String requestId) {
        String content = AiButlerSystemPrompt.EMERGENCY_RESPONSE;
        AiButlerMessage msg = butlerService.createAssistantMessagePlaceholder(sessionId, requestId);
        String structuredJson = AiButlerSystemPrompt.EMERGENCY_CARD_DATA;
        streamDirectContent(requestId, msg.getId(), content, "EMERGENCY", structuredJson);
        butlerService.completeAssistantMessage(msg.getId(), content, "EMERGENCY", structuredJson);
    }

    /** 功能未开放直接响应 */
    private void handleUnavailableResponse(Long sessionId, String requestId, String content) {
        AiButlerMessage msg = butlerService.createAssistantMessagePlaceholder(sessionId, requestId);
        streamDirectContent(requestId, msg.getId(), content, "TEXT", null);
        butlerService.completeAssistantMessage(msg.getId(), content, "TEXT", null);
    }

    /** 严重非急症响应：固定说明文字 + handoff 写入 structured_data，不调用模型 */
    private void handleMedicalTransferResponse(Long sessionId, String requestId) {
        String content = "您的问题涉及专业医疗范围，AI 管家无法给出准确建议。建议前往「名医健康圈」，由专业医师在线解答。";
        Map<String, Object> handoffData = Map.of(
                "type", "handoff",
                "urgency", "MEDICAL",
                "title", "建议前往在线咨询",
                "description", content,
                "actions", List.of(Map.of(
                        "code", "GO_TO_CONSULTATION",
                        "label", "前往咨询",
                        "targetUrl", "/consultation?tab=m2&entry=ai-butler-medical"
                ))
        );
        String structuredJson = null;
        try {
            structuredJson = objectMapper.writeValueAsString(Map.of("handoff", handoffData));
        } catch (Exception e) {
            log.warn("[AiButlerAgent] 序列化 MEDICAL handoff 失败, requestId={}", requestId, e);
        }
        AiButlerMessage msg = butlerService.createAssistantMessagePlaceholder(sessionId, requestId);
        streamDirectContent(requestId, msg.getId(), content, "TEXT", structuredJson);
        butlerService.completeAssistantMessage(msg.getId(), content, "TEXT", structuredJson);
    }

    /** 将固定文本以流式方式推送给前端（分块，避免前端感知差异） */
    private void streamDirectContent(String requestId, Long messageId, String content,
                                     String contentType, String structuredJson) {
        sseEventPublisher.publishEvent(requestId, "message.delta",
                Map.of("messageId", messageId, "delta", content));
        publishMessageCompleted(requestId, messageId, contentType, structuredJson);
        sseEventPublisher.publishEvent(requestId, "stream.completed",
                Map.of("requestId", requestId, "messageId", messageId));
    }

    private void publishMessageCompleted(String requestId, Long messageId,
                                         String contentType, String structuredJson) {
        if (structuredJson != null && !structuredJson.isBlank()) {
            sseEventPublisher.publishEvent(requestId, "message.completed",
                    Map.of(
                            "messageId", messageId,
                            "contentType", contentType,
                            "structuredJson", structuredJson
                    ));
            return;
        }

        sseEventPublisher.publishEvent(requestId, "message.completed",
                Map.of("messageId", messageId, "contentType", contentType));
    }

    /** 构造轻症咨询引导 handoff JSON（包裹在 "handoff" key 下供前端解析） */
    private String buildHandoffJson(String requestId) {
        Map<String, Object> handoffData = Map.of(
                "type", "handoff",
                "urgency", "MEDICAL",
                "title", "建议前往在线咨询",
                "description", "如需进一步了解或寻求专业医师意见，建议前往「名医健康圈」在线咨询。",
                "actions", List.of(Map.of(
                        "code", "GO_TO_CONSULTATION",
                        "label", "前往咨询",
                        "targetUrl", "/consultation?tab=m2&entry=ai-butler-minor"
                ))
        );
        try {
            return objectMapper.writeValueAsString(Map.of("handoff", handoffData));
        } catch (Exception e) {
            log.warn("[AiButlerAgent] 序列化 MINOR_AILMENT handoff 失败, requestId={}", requestId, e);
            return null;
        }
    }
    @PreDestroy
    void shutdownPrefetchExecutor() {
        intentPrefetchExecutor.shutdown();
    }

    private record RequestContext(Long userId, String requestId) {}
}
