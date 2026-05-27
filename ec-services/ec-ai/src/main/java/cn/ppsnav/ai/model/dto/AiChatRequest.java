package cn.ppsnav.ai.model.dto;

import lombok.Data;

import java.util.List;

/**
 * AI 对话请求（内部接口接收）
 */
@Data
public class AiChatRequest {

    private Long sessionId;
    /** 对话历史，最后一条为本次用户输入 */
    private List<AiMessage> messages;

    @Data
    public static class AiMessage {
        /** user / assistant */
        private String role;
        private String content;
    }
}
