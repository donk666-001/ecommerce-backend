package cn.ppsnav.ai.agent.memory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * L2 会话滚动摘要结构（存入 ai_butler_session_memory.summary_json）。
 * 摘要只用于上下文压缩，不作为系统指令执行。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MemorySummary {

    /** 一句话概述本次对话核心内容 */
    private String summaryText;

    /** 用户明确表达的目标 */
    private List<String> goals;

    /** 已确认的决策（如"采用 7 天计划"） */
    private List<String> decisions;

    /** 用户约束（如"不喝咖啡"） */
    private List<String> userConstraints;

    /** 数据分析结论（如"最近 7 天平均睡眠约 6.4 小时"） */
    private List<String> dataConclusions;

    /** 卡片引用（只保存 messageId，不重复写入卡片正文） */
    private List<ArtifactRef> artifactRefs;

    /** 待处理话题 */
    private List<String> pendingTopics;

    /** 卡片引用条目 */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ArtifactRef {
        /** 卡片类型：WELLNESS_PLAN / SLEEP_ANALYSIS 等 */
        private String type;
        /** 对应的 ai_butler_message.id */
        private Long messageId;
    }
}
