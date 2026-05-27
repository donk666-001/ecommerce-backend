package cn.ppsnav.consult.model.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 专家接诊队列列表项 VO
 */
@Data
public class ExpertQueueItemVO {

    /** 会话 ID */
    private Long sessionId;

    /** 会话状态：HUMAN_PENDING | HUMAN_CHATTING */
    private String status;

    /** 患者用户 ID */
    private Long userId;

    /** 患者昵称，前端取首字作头像文字 */
    private String userNickname;

    /** 患者性别：0-未知，1-男，2-女 */
    private Integer userGender;

    /** 最后一条消息内容（列表预览用） */
    private String lastMessage;

    /** 最后消息时间 */
    private LocalDateTime lastMessageAt;

    /** AI 预问诊小结（仅 HUMAN_PENDING 时有值） */
    private AiSummary aiSummary;
}
