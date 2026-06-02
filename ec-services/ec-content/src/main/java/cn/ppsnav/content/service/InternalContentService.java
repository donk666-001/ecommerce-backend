package cn.ppsnav.content.service;

import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeQueryDTO;

import java.util.List;

/**
 * AI 管家内部查询服务接口（供 InternalContentController 使用）
 */
public interface InternalContentService {

    /**
     * 获取用户画像摘要，不返回完整经期明细
     */
    UserProfileDTO getUserProfile(Long userId);

    /**
     * 聚合最近 7/30 天睡眠摘要；数据不足时返回稳定结构
     */
    SleepSummaryDTO getSleepSummary(Long userId, Integer days);

    /**
     * 关系型养生知识检索
     */
    List<WellnessKnowledgeDTO> searchWellnessKnowledge(WellnessKnowledgeQueryDTO request);
}
