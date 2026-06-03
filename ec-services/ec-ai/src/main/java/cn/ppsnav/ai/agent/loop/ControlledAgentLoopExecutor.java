package cn.ppsnav.ai.agent.loop;

import cn.ppsnav.ai.agent.tool.ToolContextHolder;
import cn.ppsnav.ai.monitor.AgentTokenMonitor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 受控 Agent 循环执行器。
 * 职责：
 *   1. 关闭 Spring AI 内部 Tool 自动执行（internalToolExecutionEnabled = false）
 *   2. 管理 Tool 调用轮次 / 总数 / 停滞 / 超时等终止条件
 *   3. 执行指纹检测与 Tool 结果缓存
 *   4. 将 Token 使用量上报给 AgentTokenMonitor
 *   5. 实现降级矩阵：单 Tool 失败 / 全 Tool 失败 / 模型不可用
 *
 * 最终流式回复由调用方（AiButlerAgent，Task 11）在拿到 AgentLoopResult 后执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ControlledAgentLoopExecutor {

    private final AgentTokenMonitor tokenMonitor;

    // ---- 降级：多轮全部失败视为不可用 ----
    private static final int MAX_CONSECUTIVE_FAILURE_ROUNDS = 2;

    /**
     * 执行 Tool 调用循环（非流式阶段）。
     * 循环结束后，返回包含所有 Tool 结果的 finalMessages 供最终一轮回复使用。
     *
     * @param chatModel    Spring AI ChatModel bean（DeepSeek）
     * @param messages     初始消息列表（包含 System Prompt + 会话历史 + 当前 User 消息）
     * @param allowedTools 当前意图允许调用的 @Tool 实例列表（白名单由 AiToolRegistry 提供）
     * @param state        本次请求的循环状态（调用方预先 new AgentLoopState()）
     * @param userId       服务端注入 userId（禁止模型传入）
     * @param requestId    请求 ID
     */
    public AgentLoopResult executeToolRounds(
            ChatModel chatModel,
            List<Message> messages,
            List<Object> allowedTools,
            AgentLoopState state,
            Long userId,
            String requestId) {

        // 注入 ThreadLocal，供 @Tool 方法通过 ToolContextHolder.getUserId() 读取
        ToolContextHolder.setContext(userId, requestId);

        try {
            List<Message> currentMessages = new ArrayList<>(messages);
            if (allowedTools == null || allowedTools.isEmpty()) {
                return AgentLoopResult.normal(currentMessages, state);
            }
            ToolCallback[] toolCallbacks = buildToolCallbacks(allowedTools);
            Map<String, ToolCallback> callbackMap = buildCallbackMap(toolCallbacks);
            ToolResultCache resultCache = new ToolResultCache();

            while (state.shouldContinue()) {
                // Token 预检：超过拒绝阈值则强制收敛
                if (tokenMonitor.shouldReject(state.getAccumulatedTotalTokens())) {
                    state.forceConvergence("Token 超过拒绝阈值，提前收敛");
                    break;
                }

                // 构造本轮 Prompt（携带工具白名单，关闭 Spring AI 内部执行）
                List<ToolCallback> roundTools = state.isConvergenceForced()
                        ? List.of() : List.of(toolCallbacks);

                ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                        .toolCallbacks(roundTools)
                        .internalToolExecutionEnabled(false)  // 由本执行器接管 Tool 循环
                        .build();

                // 调用模型
                ChatResponse response;
                try {
                    response = chatModel.call(new Prompt(currentMessages, options));
                } catch (Exception e) {
                    log.error("[LoopExecutor] 模型调用失败，requestId={}", requestId, e);
                    state.forceConvergence("模型不可用：" + e.getMessage());
                    return AgentLoopResult.forced("模型不可用", currentMessages, state);
                }

                // 更新 Token 计数并告警
                updateTokens(state, response);
                tokenMonitor.onTokenAccumulated(requestId, userId, state);
                state.incrementRound();

                // 模型未请求 Tool：进入最终回复阶段
                if (!response.hasToolCalls()) {
                    return AgentLoopResult.normal(currentMessages, state);
                }

                // 将含 Tool 调用请求的 AssistantMessage 加入对话
                AssistantMessage assistantMsg = response.getResult().getOutput();
                currentMessages.add(assistantMsg);

                // 逐条执行 Tool 调用
                List<ToolResponseMessage.ToolResponse> toolResponses = new ArrayList<>();
                int newFingerprintsThisRound = 0;
                int failedThisRound = 0;

                for (AssistantMessage.ToolCall toolCall : assistantMsg.getToolCalls()) {
                    // Tool 调用总数预算检查
                    if (state.getTotalToolCallCount() >= AgentLoopState.MAX_TOOL_CALLS) {
                        state.forceConvergence("Tool 调用总数达到上限 " + AgentLoopState.MAX_TOOL_CALLS);
                        break;
                    }

                    String fingerprint = ToolInvocationFingerprint.compute(
                            toolCall.name(), toolCall.arguments(), userId);

                    String toolResultJson;

                    if (resultCache.contains(fingerprint)) {
                        // 命中缓存：不重复查库
                        toolResultJson = resultCache.get(fingerprint).orElse("{}");
                        log.debug("[LoopExecutor] Tool 缓存命中，tool={}, requestId={}", toolCall.name(), requestId);
                    } else {
                        // 安全白名单验证
                        ToolCallback callback = callbackMap.get(toolCall.name());
                        if (callback == null) {
                            log.warn("[LoopExecutor] Tool 不在白名单，拒绝执行，tool={}, requestId={}",
                                    toolCall.name(), requestId);
                            toolResultJson = buildForbiddenResult(toolCall.name());
                            failedThisRound++;
                        } else {
                            // 执行 Tool（ControlledToolExecutor 内部已处理超时和异常）
                            try {
                                toolResultJson = callback.call(toolCall.arguments());
                                resultCache.put(fingerprint, toolResultJson);
                                newFingerprintsThisRound++;
                            } catch (Exception e) {
                                log.error("[LoopExecutor] Tool 调用异常，tool={}, requestId={}", toolCall.name(), requestId, e);
                                toolResultJson = buildErrorResult(toolCall.name());
                                failedThisRound++;
                            }
                        }
                        state.incrementToolCallCount();
                    }

                    toolResponses.add(new ToolResponseMessage.ToolResponse(
                            toolCall.id(), toolCall.name(), toolResultJson));
                }

                // 将 Tool 结果加入对话
                if (!toolResponses.isEmpty()) {
                    currentMessages.add(ToolResponseMessage.builder().responses(toolResponses).build());
                }

                // 降级矩阵：本轮全部失败
                if (failedThisRound > 0 && failedThisRound >= toolResponses.size()) {
                    state.recordFailureRound();
                    if (state.getConsecutiveFailureRounds() >= MAX_CONSECUTIVE_FAILURE_ROUNDS) {
                        state.forceConvergence("连续 " + MAX_CONSECUTIVE_FAILURE_ROUNDS + " 轮 Tool 全部失败");
                        break;
                    }
                }
                // 部分或全部成功时，consecutiveFailureRounds 在 recordProgressRound() 中重置

                // 停滞检测：本轮无新指纹 = 无新信息
                if (newFingerprintsThisRound == 0) {
                    state.recordStagnantRound();
                } else {
                    state.recordProgressRound();
                }

                if (state.isConvergenceForced()) {
                    break;
                }
            }

            // 到达轮次/计数/超时/停滞限制，返回已有消息供强制收敛路径使用
            String reason = state.getTerminationReason();
            if (reason == null) {
                reason = "Agent 执行轮次或调用次数已达上限";
                state.forceConvergence(reason);
            }
            return AgentLoopResult.forced(reason, currentMessages, state);

        } finally {
            ToolContextHolder.clear();
        }
    }

    // ---- 私有工具方法 ----

    private ToolCallback[] buildToolCallbacks(List<Object> toolBeans) {
        if (toolBeans == null || toolBeans.isEmpty()) {
            return new ToolCallback[0];
        }
        return ToolCallbacks.from(toolBeans.toArray());
    }

    private Map<String, ToolCallback> buildCallbackMap(ToolCallback[] callbacks) {
        Map<String, ToolCallback> map = new HashMap<>();
        for (ToolCallback cb : callbacks) {
            map.put(cb.getToolDefinition().name(), cb);
        }
        return map;
    }

    private void updateTokens(AgentLoopState state, ChatResponse response) {
        try {
            if (response.getMetadata() != null && response.getMetadata().getUsage() != null) {
                Integer prompt = response.getMetadata().getUsage().getPromptTokens();
                Integer completion = response.getMetadata().getUsage().getCompletionTokens();
                state.addTokens(
                        prompt != null ? prompt : 0,
                        completion != null ? completion : 0);
            }
        } catch (Exception e) {
            log.debug("Token 计数提取失败（可忽略）：{}", e.getMessage());
        }
    }

    private String buildForbiddenResult(String toolName) {
        return String.format(
                "{\"success\":false,\"errorCode\":\"AI_TOOL_NOT_ALLOWED\",\"message\":\"%s 不在当前意图白名单，已拒绝\",\"retryable\":false}",
                toolName);
    }

    private String buildErrorResult(String toolName) {
        return String.format(
                "{\"success\":false,\"errorCode\":\"AI_TOOL_FAILED\",\"message\":\"%s 暂时不可用，将使用已有信息继续\",\"retryable\":true}",
                toolName);
    }
}
