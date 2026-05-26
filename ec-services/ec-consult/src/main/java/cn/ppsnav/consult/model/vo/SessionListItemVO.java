package cn.ppsnav.consult.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话列表项视图对象
 */
@Data
public class SessionListItemVO {
    private Long sessionId;
    private String status;
    private ExpertInfoVO expert;
    private String lastMessage;
    private LocalDateTime lastMessageAt;
}
