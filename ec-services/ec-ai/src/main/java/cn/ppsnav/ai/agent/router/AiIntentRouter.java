package cn.ppsnav.ai.agent.router;

import cn.ppsnav.ai.agent.safety.AiSafetyGuard;
import cn.ppsnav.ai.agent.safety.RiskLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 管家意图路由器。
 * 先通过 AiSafetyGuard 做安全检查，再根据关键词归类意图。
 */
@Component
@RequiredArgsConstructor
public class AiIntentRouter {

    private final AiSafetyGuard safetyGuard;

    // 睡眠分析关键词
    private static final List<String> SLEEP_KEYWORDS = List.of(
            "睡眠分析", "分析睡眠", "睡眠质量", "睡眠报告", "睡眠数据",
            "深睡", "rem", "浅睡", "入睡困难", "失眠", "睡眠趋势"
    );

    // 计划生成关键词
    private static final List<String> PLAN_KEYWORDS = List.of(
            "养生计划", "健康计划", "制定计划", "7天计划", "30天计划",
            "七天计划", "三十天计划", "帮我规划", "健康方案"
    );

    // 商品推荐关键词
    private static final List<String> PRODUCT_KEYWORDS = List.of(
            "购买", "推荐商品", "推荐产品", "买什么", "哪款好",
            "保健品", "营养品", "推荐药", "购物车"
    );

    /**
     * 路由消息到对应意图
     * 安全检查优先，确保急症和医疗问题在模型生成前已拦截
     */
    public AgentIntent route(String message) {
        if (message == null || message.isBlank()) {
            return AgentIntent.GENERAL_CHAT;
        }

        // 1. 安全检查优先
        RiskLevel risk = safetyGuard.assess(message);
        if (risk == RiskLevel.EMERGENCY) return AgentIntent.EMERGENCY;
        if (risk == RiskLevel.MEDICAL) return AgentIntent.MEDICAL_TRANSFER;
        if (risk == RiskLevel.MINOR_AILMENT) return AgentIntent.WELLNESS_QA;

        String lower = message.toLowerCase();

        // 2. 商品推荐（首期不支持）
        for (String kw : PRODUCT_KEYWORDS) {
            if (lower.contains(kw)) return AgentIntent.PRODUCT_RECOMMENDATION_UNAVAILABLE;
        }

        // 3. 睡眠分析
        for (String kw : SLEEP_KEYWORDS) {
            if (lower.contains(kw)) return AgentIntent.SLEEP_ANALYSIS;
        }

        // 4. 计划生成
        for (String kw : PLAN_KEYWORDS) {
            if (lower.contains(kw)) return AgentIntent.PLAN_GENERATION;
        }

        // 5. 养生问答（含节气、体质、饮食、调理等）
        if (lower.contains("养生") || lower.contains("节气") || lower.contains("体质")
                || lower.contains("食疗") || lower.contains("调理") || lower.contains("经期")
                || lower.contains("作息") || lower.contains("情绪")) {
            return AgentIntent.WELLNESS_QA;
        }

        return AgentIntent.GENERAL_CHAT;
    }
}
