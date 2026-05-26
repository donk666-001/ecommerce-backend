package cn.ppsnav.consult.model.vo;

import lombok.Data;

import java.util.List;

/**
 * 咨询会话详情视图对象（含历史消息）
 */
@Data
public class SessionVO {
    private Long sessionId;
    private String status;
    private ExpertInfoVO expert;
    private AiSummary aiSummary;
    private List<MessageVO> messages;
}
