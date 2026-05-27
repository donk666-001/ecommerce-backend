package cn.ppsnav.api.ai.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * AI 对话请求 DTO（ec-consult 发送给 ec-ai）
 */
@Data
@Accessors(chain = true)
public class AiChatRequestDTO {

    /** 咨询会话 ID */
    private Long sessionId;
    /** 历史消息列表，最新一条为用户本次输入 */
    private List<AiMessageDTO> messages;
}
