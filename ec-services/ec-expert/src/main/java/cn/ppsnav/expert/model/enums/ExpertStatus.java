package cn.ppsnav.expert.model.enums;

/**
 * 专家状态枚举
 */
public enum ExpertStatus {
    /** 待审核 */
    PENDING,
    /** 已审核通过 */
    APPROVED,
    /** 已暂停 */
    SUSPENDED,
    /** 已注销 */
    REVOKED
}
