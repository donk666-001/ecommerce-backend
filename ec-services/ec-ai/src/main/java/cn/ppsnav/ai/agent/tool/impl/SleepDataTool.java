package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ControlledToolExecutor;
import cn.ppsnav.ai.agent.tool.ToolContextHolder;
import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.common.core.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * 睡眠数据 Tool。
 * 只支持 7 或 30 天；数据不足时返回稳定结构，不编造结论。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SleepDataTool {

    private final ContentFeignClient contentFeignClient;
    private final ControlledToolExecutor executor;

    @Tool(name = "getSleepData", description = "查询当前用户最近 7 或 30 天的睡眠摘要。参数 days 只允许传 7 或 30。返回平均睡眠时长、趋势、深睡比例、REM 比例、清醒次数和每日明细。数据不足时返回实际覆盖天数。")
    public ToolExecutionResult getSleepData(int days) {
        Long userId = ToolContextHolder.getUserId();
        String requestId = ToolContextHolder.getRequestId();
        if (userId == null) {
            return ToolExecutionResult.fail("AI_TOOL_PERMISSION_DENIED", "用户身份未注入，无法获取睡眠数据", false);
        }
        // 只允许 7 或 30 天
        int validDays = (days == 30) ? 30 : 7;
        return executor.execute("SleepDataTool", requestId, userId, () -> {
            Result<SleepSummaryDTO> result = contentFeignClient.getSleepSummary(userId, validDays);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                return ToolExecutionResult.fail("AI_TOOL_FAILED", "睡眠数据暂时不可用，无法生成睡眠分析", true);
            }
            return ToolExecutionResult.ok(result.getData());
        });
    }
}
