package cn.ppsnav.ai.agent.tool;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ToolExecutionResultTest {

    @Test
    void ok_factory_setsSuccessTrueAndData() {
        ToolExecutionResult result = ToolExecutionResult.ok("payload");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo("payload");
        assertThat(result.getErrorCode()).isNull();
        assertThat(result.getMessage()).isNull();
        assertThat(result.getRetryable()).isNull();
    }

    @Test
    void ok_withNullData_isAllowed() {
        ToolExecutionResult result = ToolExecutionResult.ok(null);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isNull();
    }

    @Test
    void ok_withComplexData_preservesObject() {
        record TestData(String key, int value) {}
        TestData data = new TestData("test", 42);
        ToolExecutionResult result = ToolExecutionResult.ok(data);
        assertThat(result.getData()).isEqualTo(data);
    }

    @Test
    void fail_factory_setsAllErrorFields() {
        ToolExecutionResult result = ToolExecutionResult.fail("AI_TOOL_TIMEOUT", "查询超时", true);
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("AI_TOOL_TIMEOUT");
        assertThat(result.getMessage()).isEqualTo("查询超时");
        assertThat(result.getRetryable()).isTrue();
        assertThat(result.getData()).isNull();
    }

    @Test
    void fail_notRetryable() {
        ToolExecutionResult result = ToolExecutionResult.fail("AI_TOOL_NOT_ALLOWED", "不在白名单", false);
        assertThat(result.getRetryable()).isFalse();
    }

    @Test
    void fail_doesNotSetData() {
        ToolExecutionResult result = ToolExecutionResult.fail("ERR", "error", true);
        assertThat(result.getData()).isNull();
    }

    @Test
    void manualSetterOverridesFactory() {
        ToolExecutionResult result = ToolExecutionResult.ok("original");
        result.setData("overridden");
        assertThat(result.getData()).isEqualTo("overridden");
    }
}
