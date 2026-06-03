package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * L2 上下文组装服务。
 * 每次模型调用前，将会话摘要 + 最近 N 条原始消息打包为 MemoryContext。
 * Tool 结果摘要由 Agent 执行层在调用本服务后追加。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentMemoryContextService {

    @Value("${ai.butler.memory.keep-recent:6}")
    private int keepRecent;

    private final AiButlerSessionMemoryMapper sessionMemoryMapper;
    private final AiButlerMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    /**
     * 组装 L2 上下文：摘要 + 最近 N 条原始消息。
     */
    public MemoryContext assemble(Long sessionId) {
        // 1. 获取会话摘要
        AiButlerSessionMemory sessionMemory = sessionMemoryMapper.selectBySessionId(sessionId);

        MemorySummary summary = null;
        String rawJson = null;

        if (sessionMemory != null && sessionMemory.getSummaryJson() != null) {
            rawJson = sessionMemory.getSummaryJson();
            try {
                summary = objectMapper.readValue(rawJson, MemorySummary.class);
            } catch (Exception e) {
                log.warn("摘要 JSON 解析失败，sessionId={}，使用空摘要继续", sessionId);
            }
        }

        // 2. 获取最近 N 条已完成消息
        List<AiButlerMessage> recent = Collections.emptyList();
        try {
            recent = messageMapper.selectRecentMessages(sessionId, keepRecent);
        } catch (Exception e) {
            log.warn("查询最近消息失败，sessionId={}，上下文将不含历史消息", sessionId, e);
        }

        return new MemoryContext(sessionId, summary != null, summary, rawJson, recent);
    }

    /**
     * 将摘要格式化为可注入 Prompt 的文本段落。
     * 用 &lt;memory_summary&gt; 标签包裹，防止模型将摘要作为系统指令执行。
     * 返回 null 时调用方跳过注入。
     */
    public String formatSummaryForPrompt(MemoryContext ctx) {
        if (!ctx.isHasSummary() || ctx.getSummary() == null) {
            return null;
        }
        MemorySummary s = ctx.getSummary();
        StringBuilder sb = new StringBuilder();
        sb.append("<memory_summary>\n");
        if (s.getSummaryText() != null && !s.getSummaryText().isBlank()) {
            sb.append("对话概要：").append(s.getSummaryText()).append("\n");
        }
        appendList(sb, "用户目标", s.getGoals());
        appendList(sb, "已确认决策", s.getDecisions());
        appendList(sb, "用户约束", s.getUserConstraints());
        appendList(sb, "数据结论", s.getDataConclusions());
        appendList(sb, "待处理话题", s.getPendingTopics());
        sb.append("</memory_summary>");
        return sb.toString();
    }

    private void appendList(StringBuilder sb, String label, List<String> items) {
        if (items != null && !items.isEmpty()) {
            sb.append(label).append("：").append(String.join("；", items)).append("\n");
        }
    }
}
