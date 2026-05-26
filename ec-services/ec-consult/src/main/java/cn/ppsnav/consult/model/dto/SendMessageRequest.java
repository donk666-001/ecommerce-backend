package cn.ppsnav.consult.model.dto;

import lombok.Data;

/**
 * WebSocket 发送消息请求
 */
@Data
public class SendMessageRequest {
    private Long sessionId;
    private String content;
}
