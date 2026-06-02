package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.model.entity.AiButlerMessage;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 单次模型调用前组装的 L2 上下文快照。
 * 包含：会话摘要 + 最近 N 条原始消息。
 * Tool 结果摘要由 Agent 执行层在拿到此对象后追加。
 */
@Data
@AllArgsConstructor
public class MemoryContext {

    /** 会话 ID */
    private Long sessionId;

    /** 是否存在有效摘要 */
    private boolean hasSummary;

    /** 解析后的结构化摘要（hasSummary = false 时为 null） */
    private MemorySummary summary;

    /** 摘要原始 JSON（用于传递给模型时格式化） */
    private String rawSummaryJson;

    /** 最近 N 条已完成原始消息（按 id 升序） */
    private List<AiButlerMessage> recentMessages;
}
