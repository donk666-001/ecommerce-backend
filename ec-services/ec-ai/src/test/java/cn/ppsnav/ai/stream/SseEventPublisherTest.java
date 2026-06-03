package cn.ppsnav.ai.stream;

import cn.ppsnav.ai.mapper.AiButlerStreamEventMapper;
import cn.ppsnav.ai.model.entity.AiButlerStreamEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SseEventPublisherTest {

    @Mock AiButlerStreamEventMapper streamEventMapper;

    private SseEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new SseEventPublisher(streamEventMapper, new ObjectMapper());
    }

    // ─── 事件持久化测试（不依赖 SseEmitter mock）─────────────────

    @Test
    void publishEvent_persistsEventToDb() {
        when(streamEventMapper.selectMaxSeq("req-1")).thenReturn(0L);

        publisher.publishEvent("req-1", "message.delta", "hello");

        ArgumentCaptor<AiButlerStreamEvent> captor = ArgumentCaptor.forClass(AiButlerStreamEvent.class);
        verify(streamEventMapper).insert(captor.capture());
        assertThat(captor.getValue().getRequestId()).isEqualTo("req-1");
        assertThat(captor.getValue().getEventType()).isEqualTo("message.delta");
        assertThat(captor.getValue().getEventSeq()).isEqualTo(1L);
    }

    @Test
    void publishEvent_noEmitter_doesNotThrow() {
        when(streamEventMapper.selectMaxSeq("req-2")).thenReturn(0L);

        // 无活跃 Emitter 时不应抛异常
        assertThatCode(() -> publisher.publishEvent("req-2", "message.delta", "no-push"))
                .doesNotThrowAnyException();
        verify(streamEventMapper).insert(any(AiButlerStreamEvent.class));
    }

    @Test
    void publishEvent_fieldValues_correctlySerialized() {
        when(streamEventMapper.selectMaxSeq("req-3")).thenReturn(5L);

        publisher.publishEvent("req-3", "stream.completed", "{\"success\":true}");

        ArgumentCaptor<AiButlerStreamEvent> captor = ArgumentCaptor.forClass(AiButlerStreamEvent.class);
        verify(streamEventMapper).insert(captor.capture());
        AiButlerStreamEvent persisted = captor.getValue();
        assertThat(persisted.getRequestId()).isEqualTo("req-3");
        assertThat(persisted.getEventType()).isEqualTo("stream.completed");
        assertThat(persisted.getEventSeq()).isEqualTo(6L); // maxSeq=5 → nextSeq=6
    }

    @Test
    void publishError_usesErrorEventType_andContainsCode() {
        when(streamEventMapper.selectMaxSeq("req-4")).thenReturn(0L);

        publisher.publishError("req-4", "AI_TOOL_FAILED", "工具不可用");

        ArgumentCaptor<AiButlerStreamEvent> captor = ArgumentCaptor.forClass(AiButlerStreamEvent.class);
        verify(streamEventMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("error");
        assertThat(captor.getValue().getDataJson()).contains("AI_TOOL_FAILED");
    }

    @Test
    void seqIncrementsMonotonicallyPerRequest() {
        when(streamEventMapper.selectMaxSeq("req-5")).thenReturn(0L);

        publisher.publishEvent("req-5", "evt1", "a");
        publisher.publishEvent("req-5", "evt2", "b");
        publisher.publishEvent("req-5", "evt3", "c");

        ArgumentCaptor<AiButlerStreamEvent> captor = ArgumentCaptor.forClass(AiButlerStreamEvent.class);
        verify(streamEventMapper, times(3)).insert(captor.capture());

        List<AiButlerStreamEvent> events = captor.getAllValues();
        assertThat(events.get(0).getEventSeq()).isEqualTo(1L);
        assertThat(events.get(1).getEventSeq()).isEqualTo(2L);
        assertThat(events.get(2).getEventSeq()).isEqualTo(3L);
    }

    @Test
    void seqInitializesFromDbMaxSeq() {
        when(streamEventMapper.selectMaxSeq("req-6")).thenReturn(10L);

        publisher.publishEvent("req-6", "evt", "data");

        ArgumentCaptor<AiButlerStreamEvent> captor = ArgumentCaptor.forClass(AiButlerStreamEvent.class);
        verify(streamEventMapper).insert(captor.capture());
        // maxSeq=10 → 下一个 seq=11
        assertThat(captor.getValue().getEventSeq()).isEqualTo(11L);
    }

    @Test
    void replayEvents_queriesDbWithCorrectParams() {
        when(streamEventMapper.selectAfterSeq("req-7", 5L)).thenReturn(List.of());

        publisher.replayEvents("req-7", 5L, new SseEmitter(-1L));

        verify(streamEventMapper).selectAfterSeq("req-7", 5L);
    }

    @Test
    void replayAndComplete_callsSelectAfterSeq0() {
        when(streamEventMapper.selectAfterSeq("req-8", 0L)).thenReturn(List.of());

        SseEmitter emitter = new SseEmitter(-1L);
        publisher.replayAndComplete("req-8", emitter);

        verify(streamEventMapper).selectAfterSeq("req-8", 0L);
    }

    @Test
    void registerAndUnregister_doesNotThrow() {
        SseEmitter emitter = new SseEmitter(-1L);

        assertThatCode(() -> {
            publisher.registerEmitter("req-9", emitter);
            publisher.unregisterEmitter("req-9");
        }).doesNotThrowAnyException();
    }
}
