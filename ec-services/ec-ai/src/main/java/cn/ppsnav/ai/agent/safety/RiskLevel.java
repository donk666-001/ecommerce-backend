package cn.ppsnav.ai.agent.safety;

/**
 * 风险等级枚举（服务端权威判断，前端关键词判断仅作演示）
 */
public enum RiskLevel {
    /** 急症：返回拨打 120 卡片，不调用模型 */
    EMERGENCY,
    /** 严重非急症：固定说明文字 + handoff 卡片，不调用模型 */
    MEDICAL,
    /** 常见轻症（感冒/发烧等）：AI 养生建议 + 底部 handoff 卡片 */
    MINOR_AILMENT,
    /** 一般养生问题：进入受控 Agent，原有流程 */
    WELLNESS
}
