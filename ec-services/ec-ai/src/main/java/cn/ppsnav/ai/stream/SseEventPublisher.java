package cn.ppsnav.ai.stream;

import cn.ppsnav.ai.mapper.AiButlerStreamEventMapper;
import cn.ppsnav.ai.model.entity.AiButlerStreamEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * SSE 事件发布器（先持久化后推送）。
 * 每个事件先写入 ai_butler_stream_event（事件序号唯一），再推送给活跃的 SseEmitter。
 * 支持断线后按序号重放。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SseEventPublisher {

    private final AiButlerStreamEventMapper streamEventMapper;
    private final ObjectMapper objectMapper;

    /** 活跃 SseEmitter 索引（requestId → emitter） */
    private final ConcurrentHashMap<String, SseEmitter> activeEmitters = new ConcurrentHashMap<>();

    /** 单请求序号生成器（内存，重连时从 DB 初始化） */
    private final ConcurrentHashMap<String, AtomicLong> seqGenerators = new ConcurrentHashMap<>();

    private static final Set<String> TERMINAL_EVENTS = Set.of(
            "stream.completed",
            "message.interrupted",
            "error"
    );

    // ───────────────── Emitter 管理 ─────────────────

    /**
     * 注册新的 SseEmitter，并绑定生命周期回调
     */
    public void registerEmitter(String requestId, SseEmitter emitter) {
        activeEmitters.put(requestId, emitter);
        emitter.onCompletion(() -> cleanupEmitter(requestId));
        emitter.onTimeout(() -> cleanupEmitter(requestId));
        emitter.onError(e -> cleanupEmitter(requestId));
    }

    /** 移除活跃 Emitter（但不清理序号生成器，同一请求重连可继续使用） */
    public void unregisterEmitter(String requestId) {
        activeEmitters.remove(requestId);
    }

    private void cleanupEmitter(String requestId) {
        activeEmitters.remove(requestId);
    }

    // ───────────────── 事件发布 ─────────────────

    /**
     * 发布 SSE 事件：先落库，再推送给活跃 Emitter。
     * 持久化失败时记录日志但不中断推送。
     *
     * @param requestId 请求 ID
     * @param eventType 事件类型（见 spec 10.1）
     * @param data      事件数据（将序列化为 JSON）
     */
    public void publishEvent(String requestId, String eventType, Object data) {
        String dataJson;
        try {
            dataJson = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("[SseEventPublisher] 事件序列化失败，eventType={}, requestId={}", eventType, requestId, e);
            return;
        }

        // 生成序号并持久化（先落库）
        long seq = nextSeq(requestId);
        persistEvent(requestId, seq, eventType, dataJson);

        // 推送给活跃 Emitter（后推送）
        pushToEmitter(requestId, seq, eventType, dataJson);
        completeEmitterIfTerminal(requestId, eventType);
    }

    /**
     * 发布标准化 error 事件
     */
    public void publishError(String requestId, String errorCode, String message) {
        Map<String, Object> errorData = new HashMap<>();
        errorData.put("code", errorCode);
        errorData.put("message", message);
        publishEvent(requestId, "error", errorData);
    }

    // ───────────────── 重放 ─────────────────

    /**
     * 重放 afterSeq 之后的历史事件到指定 Emitter（重连入口）
     *
     * @param requestId 请求 ID
     * @param afterSeq  已收到的最后事件序号（0 表示从头重放）
     * @param emitter   目标 Emitter
     */
    public void replayEvents(String requestId, long afterSeq, SseEmitter emitter) {
        List<AiButlerStreamEvent> events = streamEventMapper.selectAfterSeq(requestId, afterSeq);
        for (AiButlerStreamEvent event : events) {
            try {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(event.getEventSeq()))
                        .name(event.getEventType())
                        .data(event.getDataJson()));
            } catch (Exception e) {
                log.warn("[SseEventPublisher] 重放事件失败，requestId={}, seq={}", requestId, event.getEventSeq());
                return;
            }
        }
    }

    /**
     * 重放全部历史事件并关闭 Emitter（已完成请求的幂等响应）
     */
    public void replayAndComplete(String requestId, SseEmitter emitter) {
        replayEvents(requestId, 0L, emitter);
        emitter.complete();
    }

    // ───────────────── 私有工具 ─────────────────

    private long nextSeq(String requestId) {
        return seqGenerators.computeIfAbsent(requestId, k -> {
            // 重连或首次调用时从 DB 初始化（防止重启后序号重复）
            long maxSeq = streamEventMapper.selectMaxSeq(k);
            return new AtomicLong(maxSeq);
        }).incrementAndGet();
    }

    private void persistEvent(String requestId, long seq, String eventType, String dataJson) {
        try {
            AiButlerStreamEvent event = new AiButlerStreamEvent();
            event.setRequestId(requestId);
            event.setEventSeq(seq);
            event.setEventType(eventType);
            event.setDataJson(dataJson);
            streamEventMapper.insert(event);
        } catch (Exception e) {
            log.error("[SseEventPublisher] 事件持久化失败，requestId={}, eventType={}, seq={}",
                    requestId, eventType, seq, e);
        }
    }

    private void pushToEmitter(String requestId, long seq, String eventType, String dataJson) {
        SseEmitter emitter = activeEmitters.get(requestId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(seq))
                    .name(eventType)
                    .data(dataJson));
        } catch (Exception e) {
            log.warn("[SseEventPublisher] 推送失败，可能客户端已断开，requestId={}, seq={}", requestId, seq);
            cleanupEmitter(requestId);
        }
    }
    private void completeEmitterIfTerminal(String requestId, String eventType) {
        if (!TERMINAL_EVENTS.contains(eventType)) return;

        SseEmitter emitter = activeEmitters.get(requestId);
        if (emitter == null) return;

        try {
            emitter.complete();
        } catch (Exception e) {
            log.debug("[SseEventPublisher] close emitter failed, requestId={}, eventType={}", requestId, eventType, e);
        } finally {
            cleanupEmitter(requestId);
        }
    }
}
