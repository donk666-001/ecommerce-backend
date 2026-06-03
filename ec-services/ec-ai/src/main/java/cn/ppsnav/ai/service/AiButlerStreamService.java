package cn.ppsnav.ai.service;

import cn.ppsnav.ai.model.dto.butler.AiButlerChatStreamRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 管家 SSE 流服务接口（Task 10 实现完整逻辑）
 */
public interface AiButlerStreamService {

    /**
     * 处理初次对话请求（或同 requestId 的幂等重放）
     */
    SseEmitter handleChatStream(Long userId, AiButlerChatStreamRequest request);

    /**
     * 处理断线重连请求
     *
     * @param userId    当前用户
     * @param requestId 原请求 ID
     * @param afterSeq  已收到的最后事件序号（用于重放起点）
     */
    SseEmitter handleReconnect(Long userId, String requestId, long afterSeq);
}
