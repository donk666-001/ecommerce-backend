package cn.ppsnav.consult.model.enums;

/**
 * 咨询会话状态枚举
 */
public enum SessionStatus {
    /** AI 对话阶段 */
    AI_CHATTING,
    /** 转人工待接入 */
    HUMAN_PENDING,
    /** 专家在线对话 */
    HUMAN_CHATTING,
    /** 会话已关闭 */
    CLOSED
}
