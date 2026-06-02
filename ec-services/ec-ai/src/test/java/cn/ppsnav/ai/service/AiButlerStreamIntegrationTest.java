package cn.ppsnav.ai.service;

import cn.ppsnav.ai.agent.AiButlerAgent;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.model.dto.butler.AiButlerChatStreamRequest;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.service.impl.AiButlerStreamServiceImpl;
import cn.ppsnav.ai.stream.SseEventPublisher;
import cn.ppsnav.common.core.exception.BusinessException;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 管家 SSE 流服务集成测试。
 * 覆盖：幂等重放、同会话并发生成保护、断线重连、取消流。
 * 所有外部依赖（Mapper、Agent、Publisher）均 Mock，测试编排逻辑。
 */
@ExtendWith(MockitoExtension.class)
class AiButlerStreamIntegrationTest {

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

    // ────────── 幂等重放 ──────────

    @Test
    void sameRequestId_completed_replaysAllEventsAndCompletes() {
        AiButlerRequest existing = buildRequest("req-idem-1", 1L, "COMPLETED");
        when(butlerService.findExistingRequest("req-idem-1")).thenReturn(existing);

        SseEmitter emitter = streamService.handleChatStream(1L, buildReq("req-idem-1", 10L, "hello"));

        // 已完成请求：重放全部事件后关闭，不调用 Agent
        verify(sseEventPublisher).replayAndComplete(eq("req-idem-1"), any(SseEmitter.class));
        verify(butlerService, never()).createRequest(any(), anyLong(), anyLong());
        assertThat(emitter).isNotNull();
    }

    @Test
    void sameRequestId_running_registersAndReplays() {
        AiButlerRequest existing = buildRequest("req-idem-2", 1L, "RUNNING");
        when(butlerService.findExistingRequest("req-idem-2")).thenReturn(existing);

        streamService.handleChatStream(1L, buildReq("req-idem-2", 10L, "hello"));

        // 进行中请求：注册 Emitter + 重放已有事件
        verify(sseEventPublisher).registerEmitter(eq("req-idem-2"), any(SseEmitter.class));
        verify(sseEventPublisher).replayEvents(eq("req-idem-2"), eq(0L), any(SseEmitter.class));
    }

    @Test
    void sameRequestId_interrupted_replaysAndCompletes() {
        AiButlerRequest existing = buildRequest("req-idem-3", 1L, "INTERRUPTED");
        when(butlerService.findExistingRequest("req-idem-3")).thenReturn(existing);

        streamService.handleChatStream(1L, buildReq("req-idem-3", 10L, "hello"));

        verify(sseEventPublisher).replayAndComplete(eq("req-idem-3"), any(SseEmitter.class));
    }

    @Test
    void sameRequestId_failed_replaysAndCompletes() {
        AiButlerRequest existing = buildRequest("req-idem-4", 1L, "FAILED");
        when(butlerService.findExistingRequest("req-idem-4")).thenReturn(existing);

        streamService.handleChatStream(1L, buildReq("req-idem-4", 10L, "hello"));

        verify(sseEventPublisher).replayAndComplete(eq("req-idem-4"), any(SseEmitter.class));
    }

    @Test
    void sameRequestId_cancelled_replaysAndCompletes() {
        AiButlerRequest existing = buildRequest("req-idem-5", 1L, "CANCELLED");
        when(butlerService.findExistingRequest("req-idem-5")).thenReturn(existing);

        streamService.handleChatStream(1L, buildReq("req-idem-5", 10L, "hello"));

        verify(sseEventPublisher).replayAndComplete(eq("req-idem-5"), any(SseEmitter.class));
    }

    @Test
    void sameRequestId_differentUser_returnsErrorEmitter() {
        // userId=2 试图重放 userId=1 的请求
        AiButlerRequest existing = buildRequest("req-cross", 1L, "COMPLETED");
        when(butlerService.findExistingRequest("req-cross")).thenReturn(existing);

        SseEmitter emitter = streamService.handleChatStream(2L, buildReq("req-cross", 10L, "test"));

        // 不应重放他人请求
        verify(sseEventPublisher, never()).replayAndComplete(eq("req-cross"), any());
        verify(sseEventPublisher, never()).replayEvents(eq("req-cross"), anyLong(), any());
        assertThat(emitter).isNotNull();
    }

    // ────────── 同会话并发生成保护 ──────────

    @Test
    void concurrentSession_anotherRunning_returnsBusyError() {
        when(butlerService.findExistingRequest("req-new")).thenReturn(null);
        // 同会话已有 RUNNING 请求
        AiButlerRequest running = buildRequest("req-old", 1L, "RUNNING");
        when(requestMapper.selectRunningBySession(10L)).thenReturn(List.of(running));

        SseEmitter emitter = streamService.handleChatStream(1L, buildReq("req-new", 10L, "hello"));

        // 不应该创建请求或注册 Emitter
        verify(butlerService, never()).createRequest(any(), anyLong(), anyLong());
        verify(sseEventPublisher, never()).registerEmitter(any(), any());
        assertThat(emitter).isNotNull();
    }

    @Test
    void noConcurrentRunning_proceedsToCreateRequest() {
        when(butlerService.findExistingRequest("req-fresh")).thenReturn(null);
        when(requestMapper.selectRunningBySession(10L)).thenReturn(List.of()); // 无并发

        streamService.handleChatStream(1L, buildReq("req-fresh", 10L, "hello"));

        verify(butlerService).createRequest(eq("req-fresh"), eq(10L), eq(1L));
        verify(sseEventPublisher).registerEmitter(eq("req-fresh"), any(SseEmitter.class));
    }

    // ────────── 会话鉴权 ──────────

    @Test
    void forbiddenSession_returnsErrorEmitter() {
        when(butlerService.findExistingRequest("req-auth")).thenReturn(null);
        when(requestMapper.selectRunningBySession(20L)).thenReturn(List.of());
        when(butlerService.validateSessionOwnership(20L, 999L))
                .thenThrow(new BusinessException(403, "无权访问此会话"));

        SseEmitter emitter = streamService.handleChatStream(999L, buildReq("req-auth", 20L, "hello"));

        assertThat(emitter).isNotNull();
        verify(butlerService, never()).createRequest(any(), anyLong(), anyLong());
    }

    // ────────── 断线重连 ──────────

    @Test
    void reconnect_completed_replaysAndCompletes() {
        AiButlerRequest req = buildRequest("req-rc-1", 1L, "COMPLETED");
        when(butlerService.findExistingRequest("req-rc-1")).thenReturn(req);

        SseEmitter emitter = streamService.handleReconnect(1L, "req-rc-1", 5L);

        verify(sseEventPublisher).replayAndComplete(eq("req-rc-1"), any(SseEmitter.class));
        assertThat(emitter).isNotNull();
    }

    @Test
    void reconnect_running_registersAndReplays() {
        AiButlerRequest req = buildRequest("req-rc-2", 1L, "RUNNING");
        when(butlerService.findExistingRequest("req-rc-2")).thenReturn(req);

        streamService.handleReconnect(1L, "req-rc-2", 10L);

        verify(sseEventPublisher).registerEmitter(eq("req-rc-2"), any(SseEmitter.class));
        verify(sseEventPublisher).replayEvents(eq("req-rc-2"), eq(10L), any(SseEmitter.class));
    }

    @Test
    void reconnect_notFound_returnsErrorEmitter() {
        when(butlerService.findExistingRequest("req-rc-unknown")).thenReturn(null);

        SseEmitter emitter = streamService.handleReconnect(1L, "req-rc-unknown", 0L);

        // 不调用 replay（请求不存在）
        verify(sseEventPublisher, never()).replayAndComplete(any(), any());
        assertThat(emitter).isNotNull();
    }

    @Test
    void reconnect_wrongUser_returnsErrorEmitter() {
        AiButlerRequest req = buildRequest("req-rc-3", 1L, "RUNNING");
        when(butlerService.findExistingRequest("req-rc-3")).thenReturn(req);

        SseEmitter emitter = streamService.handleReconnect(999L, "req-rc-3", 0L);

        verify(sseEventPublisher, never()).replayEvents(any(), anyLong(), any());
        assertThat(emitter).isNotNull();
    }

    // ────────── 辅助方法 ──────────

    private AiButlerRequest buildRequest(String requestId, Long userId, String status) {
        AiButlerRequest r = new AiButlerRequest();
        r.setRequestId(requestId);
        r.setUserId(userId);
        r.setStatus(status);
        return r;
    }

    private AiButlerChatStreamRequest buildReq(String requestId, Long sessionId, String message) {
        AiButlerChatStreamRequest req = new AiButlerChatStreamRequest();
        req.setRequestId(requestId);
        req.setSessionId(sessionId);
        req.setMessage(message);
        return req;
    }
}
