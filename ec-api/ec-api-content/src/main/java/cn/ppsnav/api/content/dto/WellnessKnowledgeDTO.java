package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.util.List;

/**
 * 养生知识条目 DTO（关系型检索结果，供引用卡片展示）
 */
@Data
public class WellnessKnowledgeDTO {

    /** 来源表类型：solar_term_health_content / diet_therapy_recipe */
    private String sourceType;

    /** 来源记录 ID */
    private Long sourceId;

    /** 内容标题 */
    private String title;

    /** 内容摘要（200 字以内） */
    private String excerpt;

    /** 标签列表，如 ["立夏", "睡眠", "作息"] */
    private List<String> tags;
}
