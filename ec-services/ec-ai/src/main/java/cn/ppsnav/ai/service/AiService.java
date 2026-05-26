package cn.ppsnav.ai.service;

import cn.ppsnav.ai.model.dto.AiChatRequest;
import cn.ppsnav.ai.model.dto.AiSummaryRequest;
import cn.ppsnav.ai.model.vo.AiChatResponse;
import cn.ppsnav.ai.model.vo.AiSummaryVO;

/**
 * AI 服务接口（chat 对话 + summary 预问诊小结）
 */
public interface AiService {
    AiChatResponse chat(AiChatRequest request);
    AiSummaryVO generateSummary(AiSummaryRequest request);
}
