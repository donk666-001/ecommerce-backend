package cn.ppsnav.ai.agent.router;

/**
 * 受控 Agent 意图枚举
 */
public enum AgentIntent {
    /** 养生问答（展示引用） */
    WELLNESS_QA,
    /** 睡眠分析（7/30 天） */
    SLEEP_ANALYSIS,
    /** 养生计划生成（7/30 天） */
    PLAN_GENERATION,
    /** 非急症医疗转接（返回 /consultation 跳转） */
    MEDICAL_TRANSFER,
    /** 急症（直接返回急症提示，不调用模型） */
    EMERGENCY,
    /** 商品推荐未开放（明确告知，不返回模拟商品） */
    PRODUCT_RECOMMENDATION_UNAVAILABLE,
    /** 日常轻量闲聊或通用养生 */
    GENERAL_CHAT
}
