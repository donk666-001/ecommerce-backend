package cn.ppsnav.ai.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 预问诊小结生成请求（转人工时调用）
 */
@Data
public class AiSummaryRequest {

    private Long sessionId;
    private List<AiChatRequest.AiMessage> messages;
}
