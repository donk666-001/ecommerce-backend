package cn.ppsnav.consult.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * STOMP 推送帧结构
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StompMessageFrame {
    private String event;
    private Long sessionId;
    private Object data;
    private String timestamp;
}
