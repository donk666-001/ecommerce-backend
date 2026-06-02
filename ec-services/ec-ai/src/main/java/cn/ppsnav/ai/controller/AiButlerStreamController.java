package cn.ppsnav.ai.controller;

import cn.ppsnav.ai.model.dto.butler.AiButlerChatStreamRequest;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.ai.service.AiButlerStreamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 管家 SSE 流式接口
 * POST /ai-butler/chat/stream     — 初次对话
 * GET  /ai-butler/chat/stream/{requestId} — 断线重连与事件重放
 */
@Slf4j
@RestController
@RequestMapping("/ai-butler/chat")
@RequiredArgsConstructor
@Tag(name = "AI 管家流式对话", description = "SSE 流式对话、断线重连、取消")
public class AiButlerStreamController {

    private final AiButlerService aiButlerService;
    private final AiButlerStreamService aiButlerStreamService;

    /**
     * 初次流式对话（POST SSE）
     * 相同 requestId 重复提交时，转为事件重放，不再调用模型
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "发起流式对话", description = "新建请求或幂等重放；相同 requestId 不重复调用模型")
    public SseEmitter chat(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody AiButlerChatStreamRequest request) {
        return aiButlerStreamService.handleChatStream(userId, request);
    }

    /**
     * 断线重连与事件重放
     * 重放 afterSeq 之后的已持久化事件；若请求仍在运行则继续订阅
     */
    @GetMapping(value = "/stream/{requestId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "断线重连", description = "重放 afterSeq 之后的事件；运行中请求重放后继续订阅实时事件")
    public SseEmitter reconnect(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable @Parameter(description = "请求 ID") String requestId,
            @RequestParam(defaultValue = "0") @Parameter(description = "已收到的最后事件序号") long afterSeq) {
        return aiButlerStreamService.handleReconnect(userId, requestId, afterSeq);
    }
}
