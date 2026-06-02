package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ControlledToolExecutor;
import cn.ppsnav.ai.agent.tool.ToolContextHolder;
import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.common.core.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * 用户画像 Tool。
 * userId 由 ToolContextHolder 注入，不暴露给模型作为参数。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserProfileTool {

    private final ContentFeignClient contentFeignClient;
    private final ControlledToolExecutor executor;

    @Tool(name = "getUserProfile", description = "读取当前用户的养生画像，包括体质、当前节气、经期阶段、睡眠类型和画像标签。返回本次使用的数据维度。不需要任何参数。")
    public ToolExecutionResult getUserProfile() {
        Long userId = ToolContextHolder.getUserId();
        String requestId = ToolContextHolder.getRequestId();
        if (userId == null) {
            return ToolExecutionResult.fail("AI_TOOL_PERMISSION_DENIED", "用户身份未注入，无法获取画像", false);
        }
        return executor.execute("UserProfileTool", requestId, userId, () -> {
            Result<UserProfileDTO> result = contentFeignClient.getUserProfile(userId);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                return ToolExecutionResult.fail("AI_TOOL_FAILED", "用户画像暂时不可用，将使用通用养生建议", true);
            }
            return ToolExecutionResult.ok(result.getData());
        });
    }
}
