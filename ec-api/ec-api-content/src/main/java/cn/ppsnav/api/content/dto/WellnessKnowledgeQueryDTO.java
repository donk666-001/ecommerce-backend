package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.util.List;

/**
 * 养生知识检索请求 DTO
 */
@Data
public class WellnessKnowledgeQueryDTO {

    /** 检索关键词，如"立夏如何改善睡眠" */
    private String query;

    /** 标签过滤列表，如 ["立夏", "睡眠"] */
    private List<String> tags;

    /**
     * 返回条数限制，最大 5；不传默认 5
     */
    private Integer limit;
}
