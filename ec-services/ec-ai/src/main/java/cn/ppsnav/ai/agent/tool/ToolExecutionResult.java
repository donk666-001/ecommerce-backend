package cn.ppsnav.ai.agent.tool;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * 统一 Tool 执行结果封装。
 * Tool 内部异常不得直接抛给模型，一律通过此结构返回。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ToolExecutionResult {

    /** 是否成功 */
    private boolean success;

    /** 错误码（失败时必填，见 spec 14.3） */
    private String errorCode;

    /** 面向模型/用户的简短描述，不含内部堆栈、数据库信息或 Secret */
    private String message;

    /** 是否可重试 */
    private Boolean retryable;

    /** 成功时的数据载体（泛型用 Object，序列化给模型） */
    private Object data;

    public static ToolExecutionResult ok(Object data) {
        ToolExecutionResult r = new ToolExecutionResult();
        r.setSuccess(true);
        r.setData(data);
        return r;
    }

    public static ToolExecutionResult fail(String errorCode, String message, boolean retryable) {
        ToolExecutionResult r = new ToolExecutionResult();
        r.setSuccess(false);
        r.setErrorCode(errorCode);
        r.setMessage(message);
        r.setRetryable(retryable);
        return r;
    }
}
