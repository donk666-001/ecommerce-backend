package cn.ppsnav.ai.agent.loop;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * Agent 循环状态机（每次请求创建一个实例）。
 * 持有轮次、Tool 调用计数、停滞检测和 Token 累计等状态。
 */
@Slf4j
@Getter
public class AgentLoopState {

    /** 最大 Tool 调用轮次 */
    public static final int MAX_ROUNDS = 4;
    /** 最大 Tool 调用总次数 */
    public static final int MAX_TOOL_CALLS = 8;
    /** 连续无进展最大轮次 */
    public static final int MAX_STAGNANT_ROUNDS = 2;
    /** 整体超时（毫秒）*/
    public static final long MAX_TOTAL_MILLIS = 60_000L;

    private int roundCount = 0;
    private int totalToolCallCount = 0;
    private int stagnantRounds = 0;
    /** 连续全部失败轮次（降级矩阵用）*/
    private int consecutiveFailureRounds = 0;

    private boolean convergenceForced = false;
    private boolean cancelled = false;
    private String terminationReason;

    private final long startTimeMillis = System.currentTimeMillis();

    /** 累计 Prompt Token */
    private int accumulatedPromptTokens = 0;
    /** 累计 Completion Token */
    private int accumulatedCompletionTokens = 0;
    /** 累计摘要模型 Token */
    private int accumulatedSummaryTokens = 0;
    /** 模型调用总次数 */
    private int modelCallCount = 0;

    // ---- 状态判断 ----

    /**
     * 是否允许开始新一轮 Tool 循环
     */
    public boolean shouldContinue() {
        return !convergenceForced
                && !cancelled
                && roundCount < MAX_ROUNDS
                && totalToolCallCount < MAX_TOOL_CALLS
                && !isTimeout();
    }

    public boolean isTimeout() {
        return System.currentTimeMillis() - startTimeMillis > MAX_TOTAL_MILLIS;
    }

    public int getAccumulatedTotalTokens() {
        return accumulatedPromptTokens + accumulatedCompletionTokens;
    }

    // ---- 状态变更 ----

    public void incrementRound() {
        roundCount++;
    }

    public void incrementToolCallCount() {
        totalToolCallCount++;
    }

    /** 本轮有新信息，重置停滞计数 */
    public void recordProgressRound() {
        stagnantRounds = 0;
        consecutiveFailureRounds = 0;
    }

    /** 本轮无新信息（全部 Tool 命中缓存或无新 Tool 被调用），停滞计数加一 */
    public void recordStagnantRound() {
        stagnantRounds++;
        if (stagnantRounds >= MAX_STAGNANT_ROUNDS) {
            forceConvergence("连续 " + MAX_STAGNANT_ROUNDS + " 轮无新信息");
        }
    }

    /** 本轮所有 Tool 调用均失败，连续失败轮次加一 */
    public void recordFailureRound() {
        consecutiveFailureRounds++;
    }

    public void forceConvergence(String reason) {
        if (!convergenceForced) {
            convergenceForced = true;
            terminationReason = reason;
            log.info("Agent 强制收敛，原因：{}", reason);
        }
    }

    public void cancel() {
        cancelled = true;
        terminationReason = "用户主动取消";
    }

    public void addTokens(int prompt, int completion) {
        accumulatedPromptTokens += prompt;
        accumulatedCompletionTokens += completion;
        modelCallCount++;
    }

    public void addSummaryTokens(int tokens) {
        accumulatedSummaryTokens += tokens;
    }
}
