package cn.ppsnav.ai.service.impl;

import cn.ppsnav.ai.agent.AiButlerAgent;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.model.dto.butler.AiButlerChatStreamRequest;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.ai.service.AiButlerStreamService;
import cn.ppsnav.ai.stream.SseEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * AI 管家 SSE 流服务完整实现。
 * 职责：幂等检查、并发保护、会话鉴权、Emitter 生命周期管理、异步 Agent 调度。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiButlerStreamServiceImpl implements AiButlerStreamService {

    private final AiButlerService butlerService;
    private final AiButlerAgent aiButlerAgent;
    private final SseEventPublisher sseEventPublisher;
    private final AiButlerRequestMapper requestMapper;
    private final ObjectMapper objectMapper;

    /** SSE 长连接超时时间（毫秒），60 秒 */
    private static final long SSE_TIMEOUT = 60_000L;

    // ───────────────── 初次对话 / 幂等重放 ─────────────────

    @Override
    public SseEmitter handleChatStream(Long userId, AiButlerChatStreamRequest request) {
        String requestId = request.getRequestId();
        Long sessionId = request.getSessionId();

        // 1. 幂等检查：相同 requestId 不重复调用模型
        AiButlerRequest existingRequest = butlerService.findExistingRequest(requestId);
        if (existingRequest != null) {
            return handleIdempotentRequest(userId, existingRequest);
        }

        // 2. 并发保护：同会话只允许一个 RUNNING 请求
        List<AiButlerRequest> running = requestMapper.selectRunningBySession(sessionId);
        if (!running.isEmpty()) {
            return buildErrorEmitter("AI_SESSION_BUSY", "当前会话正在生成中，请稍后或先停止生成");
        }

        // 3. 校验会话归属（不通过时抛 BusinessException，由全局异常处理器转换）
        try {
            butlerService.validateSessionOwnership(sessionId, userId);
        } catch (Exception e) {
            return buildErrorEmitter("AI_SESSION_FORBIDDEN", "无权访问此会话");
        }

        // 4. 创建请求记录（RUNNING）
        butlerService.createRequest(requestId, sessionId, userId);

        // 5. 创建 SseEmitter 并注册
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        sseEventPublisher.registerEmitter(requestId, emitter);

        // 6. 异步执行 Agent（虚拟线程）
        CompletableFuture.runAsync(() -> {
            try {
                aiButlerAgent.execute(userId, sessionId, requestId, request.getMessage());
            } catch (Exception e) {
                log.error("[StreamService] Agent 执行未捕获异常, requestId={}", requestId, e);
                sseEventPublisher.publishError(requestId, "AI_AGENT_ERROR", "服务暂时不可用，请稍后重试");
                butlerService.updateRequestStatus(requestId, "FAILED");
            }
        });

        return emitter;
    }

    // ───────────────── 断线重连 ─────────────────

    @Override
    public SseEmitter handleReconnect(Long userId, String requestId, long afterSeq) {
        AiButlerRequest req = butlerService.findExistingRequest(requestId);
        if (req == null) {
            return buildErrorEmitter("AI_REQUEST_NOT_FOUND", "请求不存在，请重新发起对话");
        }
        if (!req.getUserId().equals(userId)) {
            return buildErrorEmitter("AI_SESSION_FORBIDDEN", "无权访问此请求");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        String status = req.getStatus();

        if ("COMPLETED".equals(status) || "INTERRUPTED".equals(status) ||
                "FAILED".equals(status) || "CANCELLED".equals(status)) {
            // 已结束：重放历史事件并关闭
            sseEventPublisher.replayAndComplete(requestId, emitter);
        } else if ("RUNNING".equals(status)) {
            // 进行中：先注册 Emitter，再重放历史（后续新事件会自动推送）
            sseEventPublisher.registerEmitter(requestId, emitter);
            sseEventPublisher.replayEvents(requestId, afterSeq, emitter);
        } else {
            emitter.complete();
        }

        return emitter;
    }

    // ───────────────── 私有工具 ─────────────────

    /**
     * 处理幂等请求（相同 requestId 已存在）
     */
    private SseEmitter handleIdempotentRequest(Long userId, AiButlerRequest existingRequest) {
        if (!existingRequest.getUserId().equals(userId)) {
            return buildErrorEmitter("AI_SESSION_FORBIDDEN", "无权访问此请求");
        }

        String status = existingRequest.getStatus();
        String requestId = existingRequest.getRequestId();
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        if ("COMPLETED".equals(status) || "INTERRUPTED".equals(status) ||
                "FAILED".equals(status) || "CANCELLED".equals(status)) {
            // 已结束：重放全部历史事件
            sseEventPublisher.replayAndComplete(requestId, emitter);
        } else if ("RUNNING".equals(status)) {
            // 进行中：注册 Emitter 并重放已有事件（Agent 仍在推送新事件）
            sseEventPublisher.registerEmitter(requestId, emitter);
            sseEventPublisher.replayEvents(requestId, 0L, emitter);
        } else {
            emitter.complete();
        }

        return emitter;
    }

    /**
     * 构造携带错误事件的立即结束 Emitter
     */
    private SseEmitter buildErrorEmitter(String errorCode, String message) {
        SseEmitter emitter = new SseEmitter(-1L);  // 不超时，由事件驱动关闭
        try {
            String errorJson = objectMapper.writeValueAsString(
                    Map.of("code", errorCode, "message", message));
            emitter.send(SseEmitter.event().name("error").data(errorJson));
        } catch (Exception e) {
            log.warn("[StreamService] 发送错误事件失败", e);
        }
        emitter.complete();
        return emitter;
    }
}
