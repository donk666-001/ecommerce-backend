package cn.ppsnav.ai.agent.loop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AgentLoopState 单测（覆盖循环控制逻辑，对应 ControlledAgentLoopExecutor 的循环终止条件）
 */
class AgentLoopStateTest {

    private AgentLoopState state;

    @BeforeEach
    void setUp() {
        state = new AgentLoopState();
    }

    @Test
    void initialState_shouldContinueIsTrue() {
        assertThat(state.shouldContinue()).isTrue();
        assertThat(state.isConvergenceForced()).isFalse();
        assertThat(state.isCancelled()).isFalse();
        assertThat(state.getRoundCount()).isZero();
        assertThat(state.getTotalToolCallCount()).isZero();
    }

    @Test
    void cancel_stopsLoop() {
        state.cancel();
        assertThat(state.isCancelled()).isTrue();
        assertThat(state.shouldContinue()).isFalse();
        assertThat(state.getTerminationReason()).isEqualTo("用户主动取消");
    }

    @Test
    void forceConvergence_stopsLoop() {
        state.forceConvergence("测试原因");
        assertThat(state.isConvergenceForced()).isTrue();
        assertThat(state.shouldContinue()).isFalse();
        assertThat(state.getTerminationReason()).isEqualTo("测试原因");
    }

    @Test
    void forceConvergence_idempotent_keepFirstReason() {
        state.forceConvergence("第一原因");
        state.forceConvergence("第二原因");
        // 第一次原因应保留
        assertThat(state.getTerminationReason()).isEqualTo("第一原因");
    }

    @Test
    void maxRoundsReached_stopsLoop() {
        for (int i = 0; i < AgentLoopState.MAX_ROUNDS; i++) {
            assertThat(state.shouldContinue()).isTrue();
            state.incrementRound();
        }
        assertThat(state.shouldContinue()).isFalse();
        assertThat(state.getRoundCount()).isEqualTo(AgentLoopState.MAX_ROUNDS);
    }

    @Test
    void maxToolCallsReached_stopsLoop() {
        for (int i = 0; i < AgentLoopState.MAX_TOOL_CALLS; i++) {
            state.incrementToolCallCount();
        }
        assertThat(state.shouldContinue()).isFalse();
        assertThat(state.getTotalToolCallCount()).isEqualTo(AgentLoopState.MAX_TOOL_CALLS);
    }

    @Test
    void maxStagnantRounds_forcesConvergence() {
        for (int i = 0; i < AgentLoopState.MAX_STAGNANT_ROUNDS; i++) {
            state.recordStagnantRound();
        }
        assertThat(state.isConvergenceForced()).isTrue();
        assertThat(state.shouldContinue()).isFalse();
    }

    @Test
    void recordProgressRound_resetsStagnantCount() {
        state.recordStagnantRound();
        assertThat(state.getStagnantRounds()).isEqualTo(1);
        state.recordProgressRound();
        assertThat(state.getStagnantRounds()).isZero();
    }

    @Test
    void recordProgressRound_resetsConsecutiveFailures() {
        state.recordFailureRound();
        assertThat(state.getConsecutiveFailureRounds()).isEqualTo(1);
        state.recordProgressRound();
        assertThat(state.getConsecutiveFailureRounds()).isZero();
    }

    @Test
    void recordFailureRound_incrementsCounter() {
        state.recordFailureRound();
        assertThat(state.getConsecutiveFailureRounds()).isEqualTo(1);
        state.recordFailureRound();
        assertThat(state.getConsecutiveFailureRounds()).isEqualTo(2);
    }

    @Test
    void addTokens_accumulatesCorrectly() {
        state.addTokens(1000, 500);
        state.addTokens(200, 100);
        assertThat(state.getAccumulatedPromptTokens()).isEqualTo(1200);
        assertThat(state.getAccumulatedCompletionTokens()).isEqualTo(600);
        assertThat(state.getAccumulatedTotalTokens()).isEqualTo(1800);
        assertThat(state.getModelCallCount()).isEqualTo(2);
    }

    @Test
    void addSummaryTokens_accumulatesCorrectly() {
        state.addSummaryTokens(300);
        state.addSummaryTokens(150);
        assertThat(state.getAccumulatedSummaryTokens()).isEqualTo(450);
    }

    @Test
    void isTimeout_freshState_returnsFalse() {
        // 刚创建，未超时
        assertThat(state.isTimeout()).isFalse();
    }

    @Test
    void incrementRound_tracksCount() {
        state.incrementRound();
        state.incrementRound();
        assertThat(state.getRoundCount()).isEqualTo(2);
    }

    @Test
    void incrementToolCallCount_tracksCount() {
        state.incrementToolCallCount();
        state.incrementToolCallCount();
        state.incrementToolCallCount();
        assertThat(state.getTotalToolCallCount()).isEqualTo(3);
    }
}
