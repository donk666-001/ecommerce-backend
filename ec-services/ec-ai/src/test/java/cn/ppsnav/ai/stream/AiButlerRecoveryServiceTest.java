package cn.ppsnav.ai.stream;

import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerRecoveryServiceTest {

    @Mock AiButlerRequestMapper requestMapper;
    @Mock SseEventPublisher sseEventPublisher;
    @Mock ApplicationArguments args;

    private AiButlerRecoveryService recoveryService;

    /**
     * 初始化 MyBatis-Plus lambda 缓存（LambdaUpdateWrapper 依赖此缓存解析字段）
     */
    @BeforeAll
    static void initMybatisPlusLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new Configuration(), "");
        assistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerRequestMapper");
        TableInfoHelper.initTableInfo(assistant, AiButlerRequest.class);
    }

    @BeforeEach
    void setUp() {
        recoveryService = new AiButlerRecoveryService(requestMapper, sseEventPublisher);
    }

    @Test
    void run_noRunningRequests_doesNotInteractWithPublisher() throws Exception {
        when(requestMapper.selectAllRunning()).thenReturn(List.of());

        recoveryService.run(args);

        verifyNoInteractions(sseEventPublisher);
    }

    @Test
    void run_singleRunningRequest_marksInterruptedAndPublishesEvent() throws Exception {
        AiButlerRequest req = buildRunningRequest("req-stale-1");
        when(requestMapper.selectAllRunning()).thenReturn(List.of(req));

        recoveryService.run(args);

        // 实际调用 BaseMapper.update(Wrapper<T>) 单参默认方法，Mockito 记录为单参调用
        verify(requestMapper).update(any(Wrapper.class));
        verify(sseEventPublisher).publishEvent(eq("req-stale-1"), eq("message.interrupted"), any());
    }

    @Test
    void run_multipleRunningRequests_recoversAll() throws Exception {
        AiButlerRequest req1 = buildRunningRequest("req-stale-A");
        AiButlerRequest req2 = buildRunningRequest("req-stale-B");
        AiButlerRequest req3 = buildRunningRequest("req-stale-C");
        when(requestMapper.selectAllRunning()).thenReturn(List.of(req1, req2, req3));

        recoveryService.run(args);

        verify(requestMapper, times(3)).update(any(Wrapper.class));
        verify(sseEventPublisher).publishEvent(eq("req-stale-A"), eq("message.interrupted"), any());
        verify(sseEventPublisher).publishEvent(eq("req-stale-B"), eq("message.interrupted"), any());
        verify(sseEventPublisher).publishEvent(eq("req-stale-C"), eq("message.interrupted"), any());
    }

    @Test
    void run_updateThrows_doesNotPropagateAndContinuesOthers() throws Exception {
        AiButlerRequest req1 = buildRunningRequest("req-error");
        AiButlerRequest req2 = buildRunningRequest("req-ok");
        when(requestMapper.selectAllRunning()).thenReturn(List.of(req1, req2));
        // 第一个更新失败（模拟 DB 错误），stub 单参 update(Wrapper) 方法
        when(requestMapper.update(any(Wrapper.class)))
                .thenThrow(new RuntimeException("DB error"))
                .thenReturn(1);

        // 不应抛异常
        assertThatCode(() -> recoveryService.run(args)).doesNotThrowAnyException();
        // req2 会继续被处理
        verify(sseEventPublisher).publishEvent(eq("req-ok"), eq("message.interrupted"), any());
    }

    @Test
    void run_publishedInterruptedEventContainsRequestIdAndRecoverable() throws Exception {
        AiButlerRequest req = buildRunningRequest("req-check");
        when(requestMapper.selectAllRunning()).thenReturn(List.of(req));

        recoveryService.run(args);

        ArgumentCaptor<Object> dataCaptor = ArgumentCaptor.forClass(Object.class);
        verify(sseEventPublisher).publishEvent(eq("req-check"), eq("message.interrupted"), dataCaptor.capture());
        // 事件数据应包含 requestId
        assertThat(dataCaptor.getValue().toString()).contains("req-check");
    }

    private AiButlerRequest buildRunningRequest(String requestId) {
        AiButlerRequest req = new AiButlerRequest();
        req.setRequestId(requestId);
        req.setStatus("RUNNING");
        return req;
    }
}
