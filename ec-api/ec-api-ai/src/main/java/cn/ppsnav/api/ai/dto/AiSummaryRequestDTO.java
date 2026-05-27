package cn.ppsnav.api.ai.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * AI 预问诊小结请求 DTO（转人工时调用）
 */
@Data
@Accessors(chain = true)
public class AiSummaryRequestDTO {

    /** 咨询会话 ID */
    private Long sessionId;
    /** 完整对话历史，包含 user 和 assistant 消息 */
    private List<AiMessageDTO> messages;
}
