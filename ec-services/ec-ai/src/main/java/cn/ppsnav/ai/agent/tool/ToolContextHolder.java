package cn.ppsnav.ai.agent.tool;

/**
 * Tool 执行上下文持有者（ThreadLocal）。
 * userId 由服务端注入，禁止模型传入或覆盖。
 * 每次 Tool 调用前必须调用 setContext，调用后必须调用 clear。
 */
public final class ToolContextHolder {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();

    private ToolContextHolder() {}

    public static void setContext(Long userId, String requestId) {
        USER_ID.set(userId);
        REQUEST_ID.set(requestId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static String getRequestId() {
        return REQUEST_ID.get();
    }

    public static void clear() {
        USER_ID.remove();
        REQUEST_ID.remove();
    }
}
