package cn.ppsnav.expert.model.enums;

/**
 * 认证申请状态枚举
 */
public enum ApplicationStatus {
    /** 已提交 */
    SUBMITTED,
    /** 审核中 */
    REVIEWING,
    /** 审核通过 */
    APPROVED,
    /** 审核驳回 */
    REJECTED,
    /** 已撤回 */
    WITHDRAWN,
    /** 已签约 */
    SIGNED,
    /** 已开通 */
    ACTIVATED
}
