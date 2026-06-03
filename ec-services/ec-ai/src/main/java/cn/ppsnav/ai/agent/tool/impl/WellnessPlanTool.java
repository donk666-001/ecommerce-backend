package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 养生计划生成 Tool。
 * 仅允许 7 或 30 天计划；不展示社区打卡或商品动作；
 * 计划内容由 Agent 根据已获取的画像、睡眠和知识结果生成。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WellnessPlanTool {

    @Tool(name = "generateWellnessPlan",
          description = "生成 7 天或 30 天结构化养生计划卡片。参数：days（只允许 7 或 30），goal（计划目标，例如改善睡眠）。计划基于已获取的用户画像、睡眠摘要和知识来源。不包含社区打卡或商品购买动作。")
    public ToolExecutionResult generateWellnessPlan(int days, String goal) {
        // 只允许 7 或 30 天
        int validDays = (days == 30) ? 30 : 7;
        if (goal == null || goal.isBlank()) {
            goal = "日常养生调理";
        }

        // 返回计划卡片骨架结构，Agent 会结合上下文中已获取的画像和知识来填充具体内容
        Map<String, Object> planCard = Map.of(
                "type", "wellness_plan",
                "durationDays", validDays,
                "goal", goal,
                "instruction", "请根据上下文中的用户画像、睡眠摘要和知识引用，填充具体的 dimensions 和 dailyItems，不得包含社区打卡按钮或商品购买链接"
        );

        log.info("[WellnessPlanTool] 生成计划骨架: days={}, goal={}", validDays, goal);
        return ToolExecutionResult.ok(planCard);
    }
}
