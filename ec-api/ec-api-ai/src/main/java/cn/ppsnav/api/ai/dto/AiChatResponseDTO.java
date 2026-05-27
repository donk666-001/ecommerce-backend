package cn.ppsnav.api.ai.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * AI 对话响应 DTO
 */
@Data
@Accessors(chain = true)
public class AiChatResponseDTO {

    /** AI 回复文本 */
    private String content;
    /** 结束原因：stop / length / content_filter */
    private String finishReason;
}
