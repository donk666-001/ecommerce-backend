package cn.ppsnav.ai.agent.tool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ControlledToolExecutorTest {

    private ControlledToolExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new ControlledToolExecutor();
    }

    @Test
    void successfulAction_returnsSuccessResult() {
        ToolExecutionResult result = executor.execute("testTool", "req-1", 1L,
                () -> ToolExecutionResult.ok("payload"));
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo("payload");
        assertThat(result.getErrorCode()).isNull();
    }

    @Test
    void exceptionInAction_returnsFailResult() {
        ToolExecutionResult result = executor.execute("failTool", "req-2", 1L,
                () -> { throw new RuntimeException("tool exploded"); });
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("AI_TOOL_FAILED");
        assertThat(result.getRetryable()).isTrue();
        assertThat(result.getMessage()).contains("failTool");
    }

    @Test
    void timeoutAction_returnsTimeoutResult() {
        ToolExecutionResult result = executor.execute("slowTool", "req-3", 1L,
                () -> {
                    try { Thread.sleep(15_000); } catch (InterruptedException ignored) {}
                    return ToolExecutionResult.ok("never-reached");
                });
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("AI_TOOL_TIMEOUT");
        assertThat(result.getRetryable()).isTrue();
    }

    @Test
    void nullUserId_stillExecutes() {
        ToolExecutionResult result = executor.execute("tool", "req-4", null,
                () -> ToolExecutionResult.ok("ok"));
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void multipleSuccessiveCalls_allSucceed() {
        for (int i = 1; i <= 3; i++) {
            int finalI = i;
            ToolExecutionResult result = executor.execute("tool" + i, "req-" + i, (long) i,
                    () -> ToolExecutionResult.ok("result-" + finalI));
            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getData()).isEqualTo("result-" + finalI);
        }
    }
}
