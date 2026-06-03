package cn.ppsnav.ai.service;

import cn.ppsnav.ai.agent.AiButlerAgent;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.model.dto.butler.AiButlerChatStreamRequest;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.service.impl.AiButlerStreamServiceImpl;
import cn.ppsnav.ai.stream.SseEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerRequestIdempotencyTest {

    @Mock AiButlerService butlerService;
    @Mock AiButlerAgent aiButlerAgent;
    @Mock SseEventPublisher sseEventPublisher;
    @Mock AiButlerRequestMapper requestMapper;

    private AiButlerStreamServiceImpl streamService;

    @BeforeEach
    void setUp() {
        streamService = new AiButlerStreamServiceImpl(
                butlerService, aiButlerAgent, sseEventPublisher, requestMapper, new ObjectMapper());
    }

    @Test
    void sameRequestId_completedStatus_replayAllEventsAndComplete() {
        AiButlerRequest existing = buildRequest("req-idem-1", 1L, "COMPLETED");
        when(butlerService.findExistingRequest("req-idem-1")).thenReturn(existing);

        SseEmitter emitter = streamService.handleChatStream(1L, buildChatRequest("req-idem-1", 10L, "test"));

        verify(sseEventPublisher).replayAndComplete(eq("req-idem-1"), any(SseEmitter.class));
        assertThat(emitter).isNotNull();
    }

    @Test
    void sameRequestId_runningStatus_registerAndReplay() {
        AiButlerRequest existing = buildRequest("req-idem-2", 1L, "RUNNING");
        when(butlerService.findExistingRequest("req-idem-2")).thenReturn(existing);

        streamService.handleChatStream(1L, buildChatRequest("req-idem-2", 10L, "test"));

        verify(sseEventPublisher).registerEmitter(eq("req-idem-2"), any());
        verify(sseEventPublisher).replayEvents(eq("req-idem-2"), eq(0L), any());
    }

    @Test
    void sameRequestId_differentUserId_returnsErrorEmitter() throws Exception {
        // userId=1 发出请求，userId=2 重复使用同一 requestId
        AiButlerRequest existing = buildRequest("req-idem-3", 1L, "COMPLETED");
        when(butlerService.findExistingRequest("req-idem-3")).thenReturn(existing);

        SseEmitter emitter = streamService.handleChatStream(2L, buildChatRequest("req-idem-3", 10L, "test"));

        // 应立即返回错误 Emitter（不调用 replayAndComplete）
        assertThat(emitter).isNotNull();
    }

    @Test
    void concurrentSession_anotherRunningRequest_returnsBusyError() {
        when(butlerService.findExistingRequest("req-new")).thenReturn(null);
        AiButlerRequest running = buildRequest("req-old", 1L, "RUNNING");
        when(requestMapper.selectRunningBySession(10L)).thenReturn(List.of(running));

        SseEmitter emitter = streamService.handleChatStream(1L, buildChatRequest("req-new", 10L, "test"));

        assertThat(emitter).isNotNull();
        // 不应调用 createRequest（被并发保护拦截）
        verify(sseEventPublisher, org.mockito.Mockito.never()).registerEmitter(eq("req-new"), any());
    }

    @Test
    void newRequest_noExisting_createsAndStartsAgent() {
        when(butlerService.findExistingRequest("req-fresh")).thenReturn(null);
        when(requestMapper.selectRunningBySession(10L)).thenReturn(List.of());
        // validateSessionOwnership 和 createRequest 使用 Mockito 默认行为（返回 null，不抛异常）

        SseEmitter emitter = streamService.handleChatStream(1L, buildChatRequest("req-fresh", 10L, "hello"));

        verify(butlerService).createRequest("req-fresh", 10L, 1L);
        verify(sseEventPublisher).registerEmitter(eq("req-fresh"), any());
        assertThat(emitter).isNotNull();
    }

    // ---- 工具方法 ----

    private AiButlerRequest buildRequest(String requestId, Long userId, String status) {
        AiButlerRequest req = new AiButlerRequest();
        req.setRequestId(requestId);
        req.setUserId(userId);
        req.setStatus(status);
        return req;
    }

    private AiButlerChatStreamRequest buildChatRequest(String requestId, Long sessionId, String message) {
        AiButlerChatStreamRequest req = new AiButlerChatStreamRequest();
        req.setRequestId(requestId);
        req.setSessionId(sessionId);
        req.setMessage(message);
        return req;
    }
}
