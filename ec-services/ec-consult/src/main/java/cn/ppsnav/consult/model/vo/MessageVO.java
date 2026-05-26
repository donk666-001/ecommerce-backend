package cn.ppsnav.consult.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息视图对象
 */
@Data
public class MessageVO {
    private Long id;
    /** user / ai / expert / system */
    private String senderType;
    /** text / ai_summary / system_event */
    private String contentType;
    private String content;
    private LocalDateTime createdAt;
}
