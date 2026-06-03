package cn.ppsnav.ai.monitor;

import cn.ppsnav.ai.agent.loop.AgentLoopState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Agent Token 监控器（Singleton）。
 * 记录每次请求的 Token 使用量并执行阈值告警或强制收敛。
 * 日用量通过内存 AtomicLong 追踪（服务重启重置，适合告警用途）。
 */
@Slf4j
@Service
public class AgentTokenMonitor {

    @Value("${ai.butler.token-monitor.warn-total-tokens:12000}")
    private int warnTotalTokens;

    @Value("${ai.butler.token-monitor.reject-total-tokens:20000}")
    private int rejectTotalTokens;

    @Value("${ai.butler.token-monitor.warn-tool-rounds:3}")
    private int warnToolRounds;

    @Value("${ai.butler.token-monitor.daily-user-token-alert:100000}")
    private long dailyUserTokenAlert;

    /** 每用户日累计 Token（内存，服务重启重置） */
    private final ConcurrentHashMap<Long, AtomicLong> userDailyTokens = new ConcurrentHashMap<>();

    /**
     * 判断当前累计 Token 是否超过拒绝阈值（需强制收敛）。
     */
    public boolean shouldReject(int totalTokens) {
        return totalTokens >= rejectTotalTokens;
    }

    /**
     * 判断当前累计 Token 是否超过告警阈值。
     */
    public boolean shouldWarn(int totalTokens) {
        return totalTokens >= warnTotalTokens;
    }

    /**
     * 每次模型调用后更新状态并执行告警检查。
     * 若超过拒绝阈值，强制触发 Agent 收敛。
     *
     * @param requestId 请求 ID
     * @param userId    用户 ID
     * @param state     当前 Agent 循环状态
     */
    public void onTokenAccumulated(String requestId, Long userId, AgentLoopState state) {
        int total = state.getAccumulatedTotalTokens();

        // 单请求 Token 拒绝阈值
        if (shouldReject(total)) {
            log.warn("[TokenMonitor] 请求 Token 超过拒绝阈值，强制收敛。requestId={}, total={}, threshold={}",
                    requestId, total, rejectTotalTokens);
            state.forceConvergence("Token 超过上限（" + total + "/" + rejectTotalTokens + "）");
        } else if (shouldWarn(total)) {
            log.warn("[TokenMonitor] 请求 Token 接近上限。requestId={}, total={}, threshold={}",
                    requestId, total, warnTotalTokens);
        }

        // Tool 调用轮次告警
        if (state.getRoundCount() >= warnToolRounds) {
            log.warn("[TokenMonitor] Tool 调用轮次达到告警值。requestId={}, rounds={}", requestId, state.getRoundCount());
        }

        // 日用量累计
        if (userId != null) {
            long userDailyTotal = userDailyTokens
                    .computeIfAbsent(userId, k -> new AtomicLong(0))
                    .addAndGet(total);
            if (userDailyTotal >= dailyUserTokenAlert) {
                log.error("[TokenMonitor] 用户日 Token 超过告警阈值，请排查异常使用。" +
                        "userId={}, dailyTotal={}, threshold={}", userId, userDailyTotal, dailyUserTokenAlert);
            }
        }
    }

    /**
     * 记录摘要模型 Token（不触发收敛，单独计入 summaryTokens）。
     */
    public void onSummaryTokens(String requestId, Long userId, int tokens) {
        log.debug("[TokenMonitor] 摘要 Token 记录。requestId={}, summaryTokens={}", requestId, tokens);
        if (userId != null) {
            userDailyTokens.computeIfAbsent(userId, k -> new AtomicLong(0)).addAndGet(tokens);
        }
    }
}
