package cn.ppsnav.ai.model.vo;

import lombok.Data;

/**
 * AI 对话响应
 */
@Data
public class AiChatResponse {

    private String content;
    private String finishReason;
}
