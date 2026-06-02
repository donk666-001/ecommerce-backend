package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.Collectors;

/**
 * L2 滚动摘要压缩器。
 * 触发条件：
 *   1. 未压缩的 COMPLETED 消息数 > compress-threshold（默认 20）
 *   2. Token 接近阈值时由 AgentTokenMonitor 调用强制触发
 *
 * 约束：
 *   - 使用独立摘要 ChatClient（无 Tool，无 SSE）
 *   - 原始消息永久保留，本类不得删除历史消息
 *   - 模型失败或输出非法 JSON 时，保留旧摘要，不阻断主流程
 */
@Slf4j
@Service
public class RollingMemoryCompressor {

    @Value("${ai.butler.memory.compress-threshold:20}")
    private int compressThreshold;

    @Value("${ai.butler.memory.keep-recent:6}")
    private int keepRecent;

    @Value("${ai.butler.memory.max-summary-chars:800}")
    private int maxSummaryChars;

    private final AiButlerSessionMemoryMapper sessionMemoryMapper;
    private final AiButlerMessageMapper messageMapper;
    private final SessionMemoryService sessionMemoryService;
    private final ObjectMapper objectMapper;
    private final ChatClient summaryChatClient;
    private final ExecutorService asyncExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final Set<Long> sessionsInFlight = ConcurrentHashMap.newKeySet();

    public RollingMemoryCompressor(
            AiButlerSessionMemoryMapper sessionMemoryMapper,
            AiButlerMessageMapper messageMapper,
            SessionMemoryService sessionMemoryService,
            ObjectMapper objectMapper,
            @Qualifier("summaryChatClient") ChatClient summaryChatClient) {
        this.sessionMemoryMapper = sessionMemoryMapper;
        this.messageMapper = messageMapper;
        this.sessionMemoryService = sessionMemoryService;
        this.objectMapper = objectMapper;
        this.summaryChatClient = summaryChatClient;
    }

    /**
     * Run best-effort memory compression in the background so the current
     * request can reach the first token sooner.
     */
    public void scheduleCompressIfNeeded(Long sessionId) {
        if (sessionId == null) {
            return;
        }
        if (!sessionsInFlight.add(sessionId)) {
            log.debug("Memory compression already scheduled, sessionId={}", sessionId);
            return;
        }
        try {
            asyncExecutor.submit(() -> {
                try {
                    compressIfNeeded(sessionId);
                } finally {
                    sessionsInFlight.remove(sessionId);
                }
            });
        } catch (RejectedExecutionException e) {
            sessionsInFlight.remove(sessionId);
            log.warn("Failed to schedule memory compression, sessionId={}", sessionId, e);
        }
    }

    /**
     * 未压缩消息数超过阈值时触发压缩（正常路径）。
     */
    public void compressIfNeeded(Long sessionId) {
        try {
            doCompress(sessionId, false);
        } catch (Exception e) {
            log.error("摘要压缩异常，sessionId={}，保留旧摘要", sessionId, e);
        }
    }

    /**
     * Token 接近硬阈值时由 AgentTokenMonitor 调用强制触发。
     */
    public void compressForTokenSaving(Long sessionId) {
        log.info("Token 接近阈值，强制触发摘要压缩，sessionId={}", sessionId);
        try {
            doCompress(sessionId, true);
        } catch (Exception e) {
            log.error("强制摘要压缩异常，sessionId={}，保留旧摘要", sessionId, e);
        }
    }

    private void doCompress(Long sessionId, boolean forced) {
        AiButlerSessionMemory sessionMemory = sessionMemoryMapper.selectBySessionId(sessionId);
        long coveredId = (sessionMemory != null && sessionMemory.getCoveredMessageId() != null)
                ? sessionMemory.getCoveredMessageId() : 0L;

        // 获取全部未压缩 COMPLETED 消息
        List<AiButlerMessage> allUncompressed = messageMapper.selectUncompressedMessages(
                sessionId, coveredId, Integer.MAX_VALUE);

        int toCompressCount = allUncompressed.size() - keepRecent;
        if (!forced && toCompressCount < compressThreshold) {
            // 未到阈值且非强制
            return;
        }
        if (toCompressCount <= 0) {
            // 消息总数 <= keepRecent，无需压缩
            return;
        }

        // 待压缩：排除最近 keepRecent 条，保留其原始形式
        List<AiButlerMessage> toCompress = allUncompressed.subList(0, toCompressCount);
        Long newCoveredMessageId = toCompress.get(toCompress.size() - 1).getId();

        // 构造摘要 Prompt
        String oldSummaryText = extractSummaryText(sessionMemory);
        String messagesText = buildMessagesText(toCompress);
        String promptContent = buildCompressPrompt(oldSummaryText, messagesText);

        // 调用专用摘要 ChatClient（无 Tool，无 SSE）
        String newSummaryJson;
        try {
            String raw = summaryChatClient.prompt()
                    .user(promptContent)
                    .call()
                    .content();
            newSummaryJson = extractJsonFromResponse(raw);
            // 校验 JSON 结构合法
            objectMapper.readValue(newSummaryJson, MemorySummary.class);
        } catch (Exception e) {
            log.warn("摘要模型失败或输出非法 JSON，sessionId={}，保留旧摘要", sessionId, e);
            return;
        }

        // 乐观锁持久化（失败时 SessionMemoryService 内部重试一次）
        sessionMemoryService.saveOrUpdate(sessionId, newSummaryJson, newCoveredMessageId, toCompressCount);
        log.info("摘要压缩完成，sessionId={}，压缩消息数={}，coveredMessageId={}",
                sessionId, toCompressCount, newCoveredMessageId);
    }

    private String buildCompressPrompt(String oldSummaryText, String messagesText) {
        return String.format("""
                你是一个对话摘要助手。将以下对话历史压缩为结构化 JSON 摘要，供后续对话使用。

                ## 上一版摘要（如有）
                %s

                ## 待压缩的对话记录
                %s

                ## 输出要求
                - 只输出合法 JSON，不加任何解释或代码块标记
                - 严格按照以下格式，字段可以为空列表
                - summaryText 不超过 %d 字

                {"summaryText":"...","goals":[],"decisions":[],"userConstraints":[],"dataConclusions":[],"artifactRefs":[],"pendingTopics":[]}
                """,
                oldSummaryText.isBlank() ? "无" : oldSummaryText,
                messagesText,
                maxSummaryChars);
    }

    private String buildMessagesText(List<AiButlerMessage> messages) {
        return messages.stream()
                .map(m -> {
                    String contentText = m.getContent() != null ? m.getContent() : "[" + m.getContentType() + "]";
                    return "[" + m.getRole() + "] " + truncate(contentText, 300);
                })
                .collect(Collectors.joining("\n"));
    }

    private String extractSummaryText(AiButlerSessionMemory sessionMemory) {
        if (sessionMemory == null || sessionMemory.getSummaryJson() == null) {
            return "";
        }
        try {
            MemorySummary s = objectMapper.readValue(sessionMemory.getSummaryJson(), MemorySummary.class);
            return s.getSummaryText() != null ? s.getSummaryText() : "";
        } catch (Exception e) {
            return sessionMemory.getSummaryJson();
        }
    }

    /**
     * 从模型响应中提取 JSON（处理模型可能输出的 Markdown 代码块）
     */
    private String extractJsonFromResponse(String raw) {
        if (raw == null) return "{}";
        String trimmed = raw.strip();
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf('\n');
            int end = trimmed.lastIndexOf("```");
            if (start >= 0 && end > start) {
                return trimmed.substring(start + 1, end).strip();
            }
        }
        return trimmed;
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() > maxLen ? s.substring(0, maxLen) + "..." : s;
    }

    @PreDestroy
    void shutdownExecutor() {
        asyncExecutor.shutdown();
    }
}
