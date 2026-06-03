package cn.ppsnav.ai.monitor;

import cn.ppsnav.ai.agent.loop.AgentLoopState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class AgentTokenMonitorTest {

    private AgentTokenMonitor monitor;

    @BeforeEach
    void setUp() {
        monitor = new AgentTokenMonitor();
        // 注入 @Value 字段（单元测试无 Spring 上下文，使用 ReflectionTestUtils）
        ReflectionTestUtils.setField(monitor, "warnTotalTokens", 12000);
        ReflectionTestUtils.setField(monitor, "rejectTotalTokens", 20000);
        ReflectionTestUtils.setField(monitor, "warnToolRounds", 3);
        ReflectionTestUtils.setField(monitor, "dailyUserTokenAlert", 100000L);
    }

    @Test
    void shouldReject_belowThreshold_returnsFalse() {
        assertThat(monitor.shouldReject(19999)).isFalse();
    }

    @Test
    void shouldReject_atThreshold_returnsTrue() {
        assertThat(monitor.shouldReject(20000)).isTrue();
    }

    @Test
    void shouldReject_aboveThreshold_returnsTrue() {
        assertThat(monitor.shouldReject(25000)).isTrue();
    }

    @Test
    void shouldWarn_belowThreshold_returnsFalse() {
        assertThat(monitor.shouldWarn(11999)).isFalse();
    }

    @Test
    void shouldWarn_atThreshold_returnsTrue() {
        assertThat(monitor.shouldWarn(12000)).isTrue();
    }

    @Test
    void shouldWarn_aboveThreshold_returnsTrue() {
        assertThat(monitor.shouldWarn(15000)).isTrue();
    }

    @Test
    void onTokenAccumulated_belowReject_doesNotForceConvergence() {
        AgentLoopState state = new AgentLoopState();
        state.addTokens(5000, 4000); // total = 9000 < 12000 warn
        monitor.onTokenAccumulated("req-1", 1L, state);
        assertThat(state.isConvergenceForced()).isFalse();
    }

    @Test
    void onTokenAccumulated_aboveRejectThreshold_forcesConvergence() {
        AgentLoopState state = new AgentLoopState();
        state.addTokens(15000, 6000); // total = 21000 > 20000 reject
        monitor.onTokenAccumulated("req-2", 1L, state);
        assertThat(state.isConvergenceForced()).isTrue();
    }

    @Test
    void onTokenAccumulated_exactlyAtRejectThreshold_forcesConvergence() {
        AgentLoopState state = new AgentLoopState();
        state.addTokens(15000, 5000); // total = 20000
        monitor.onTokenAccumulated("req-3", 1L, state);
        assertThat(state.isConvergenceForced()).isTrue();
    }

    @Test
    void onTokenAccumulated_nullUserId_doesNotThrow() {
        AgentLoopState state = new AgentLoopState();
        state.addTokens(1000, 1000);
        assertThatCode(() -> monitor.onTokenAccumulated("req-4", null, state))
                .doesNotThrowAnyException();
    }

    @Test
    void onSummaryTokens_doesNotThrow() {
        assertThatCode(() -> monitor.onSummaryTokens("req-5", 1L, 500))
                .doesNotThrowAnyException();
    }

    @Test
    void onSummaryTokens_nullUserId_doesNotThrow() {
        assertThatCode(() -> monitor.onSummaryTokens("req-6", null, 200))
                .doesNotThrowAnyException();
    }
}
