package cn.ppsnav.ai.agent.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;
import java.util.function.Supplier;

/**
 * 统一 Tool 执行包装器。
 * 职责：参数校验 -> 超时控制 -> 异常捕获 -> 统一日志
 * userId 由服务端上下文注入，模型传入的 userId 一律忽略。
 */
@Slf4j
@Component
public class ControlledToolExecutor {

    /** 单个 Tool 默认超时（秒） */
    private static final int DEFAULT_TIMEOUT_SECONDS = 5;

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * 执行 Tool，超时或异常时返回结构化失败结果
     *
     * @param toolName  Tool 名称（用于日志和指纹）
     * @param requestId 请求 ID
     * @param userId    服务端注入的 userId，禁止从模型参数覆盖
     * @param action    实际 Tool 逻辑
     */
    public ToolExecutionResult execute(String toolName, String requestId, Long userId,
                                       Supplier<ToolExecutionResult> action) {
        long start = System.currentTimeMillis();
        Future<ToolExecutionResult> future = executor.submit(action::get);
        try {
            ToolExecutionResult result = future.get(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long elapsed = System.currentTimeMillis() - start;
            log.info("[ControlledToolExecutor] toolName={}, requestId={}, userId={}, durationMs={}, success={}",
                    toolName, requestId, userId, elapsed, result.isSuccess());
            return result;
        } catch (TimeoutException e) {
            future.cancel(true);
            log.warn("[ControlledToolExecutor] Tool 超时: toolName={}, requestId={}", toolName, requestId);
            return ToolExecutionResult.fail("AI_TOOL_TIMEOUT", toolName + " 查询超时，请稍后重试", true);
        } catch (Exception e) {
            log.error("[ControlledToolExecutor] Tool 执行异常: toolName={}, requestId={}, error={}",
                    toolName, requestId, e.getMessage());
            return ToolExecutionResult.fail("AI_TOOL_FAILED", toolName + " 暂时不可用", true);
        }
    }
}
