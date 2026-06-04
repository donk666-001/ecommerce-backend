package cn.ppsnav.ai.agent.tool;

import cn.ppsnav.ai.agent.router.AgentIntent;
import cn.ppsnav.ai.agent.tool.impl.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tool 白名单注册表。
 * 每种意图只能获得被允许的 Tool 实例；
 * 禁止提供任意 URL、任意 SQL 或通用 Bean 调用工具。
 */
@Component
@RequiredArgsConstructor
public class AiToolRegistry {

    private final UserProfileTool userProfileTool;
    private final SleepDataTool sleepDataTool;
    private final WellnessKnowledgeTool wellnessKnowledgeTool;
    private final WellnessPlanTool wellnessPlanTool;
    private final ProductRecommendationTool productRecommendationTool;
    private final ConsultTransferTool consultTransferTool;

    /**
     * 按意图返回允许调用的 Tool 列表
     *
     * @param intent 已路由的意图
     * @return 允许调用的 Tool 实例（空列表 = 不调用任何 Tool）
     */
    public List<Object> getToolsForIntent(AgentIntent intent) {
        return switch (intent) {
            case WELLNESS_QA -> List.of(wellnessKnowledgeTool, userProfileTool);
            case SLEEP_ANALYSIS, PLAN_GENERATION -> List.of();
            case PRODUCT_RECOMMENDATION ->
                    List.of(userProfileTool, productRecommendationTool);
            case MEDICAL_TRANSFER -> List.of(consultTransferTool);
            // 急症、日常聊天不使用任何 Tool
            case EMERGENCY -> List.of();
            case GENERAL_CHAT -> List.of(wellnessKnowledgeTool);
        };
    }
}
