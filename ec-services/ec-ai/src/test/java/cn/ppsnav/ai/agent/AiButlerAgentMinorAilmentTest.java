package cn.ppsnav.ai.agent;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.ai.agent.loop.AgentLoopResult;
import cn.ppsnav.ai.agent.loop.AgentLoopState;
import cn.ppsnav.ai.agent.loop.ControlledAgentLoopExecutor;
import cn.ppsnav.ai.agent.memory.AgentMemoryContextService;
import cn.ppsnav.ai.agent.memory.MemoryContext;
import cn.ppsnav.ai.agent.memory.RollingMemoryCompressor;
import cn.ppsnav.ai.agent.router.AgentIntent;
import cn.ppsnav.ai.agent.router.AiIntentRouter;
import cn.ppsnav.ai.agent.safety.AiSafetyGuard;
import cn.ppsnav.ai.agent.safety.RiskLevel;
import cn.ppsnav.ai.agent.tool.AiToolRegistry;
import cn.ppsnav.ai.agent.tool.impl.ConsultTransferTool;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.ai.stream.SseEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerAgentMinorAilmentTest {

    @Mock AiSafetyGuard safetyGuard;
    @Mock AiIntentRouter intentRouter;
    @Mock AgentMemoryContextService memoryContextService;
    @Mock RollingMemoryCompressor memoryCompressor;
    @Mock AiToolRegistry toolRegistry;
    @Mock ContentFeignClient contentFeignClient;
    @Mock ConsultTransferTool consultTransferTool;
    @Mock ControlledAgentLoopExecutor loopExecutor;
    @Mock SseEventPublisher sseEventPublisher;
    @Mock AiButlerService butlerService;
    @Mock ChatModel chatModel;

    private AiButlerAgent agent;

    @BeforeEach
    void setUp() {
        agent = new AiButlerAgent(
                safetyGuard, intentRouter, memoryContextService, memoryCompressor,
                toolRegistry, contentFeignClient, consultTransferTool, loopExecutor, sseEventPublisher,
                butlerService, chatModel, new ObjectMapper());
    }

    @Test
    void minorAilmentRisk_runsAiAndAppendsHandoffInStructuredData() {
        // Given
        when(safetyGuard.assess("我最近感冒了")).thenReturn(RiskLevel.MINOR_AILMENT);

        AiButlerMessage userMsg = new AiButlerMessage();
        userMsg.setId(1L);
        when(butlerService.saveUserMessage(2L, "req-minor", "我最近感冒了")).thenReturn(userMsg);

        AiButlerMessage placeholder = new AiButlerMessage();
        placeholder.setId(20L);
        when(butlerService.createAssistantMessagePlaceholder(2L, "req-minor")).thenReturn(placeholder);

        MemoryContext memCtx = new MemoryContext(2L, false, null, null, List.of());
        when(memoryContextService.assemble(2L)).thenReturn(memCtx);
        when(memoryContextService.formatSummaryForPrompt(memCtx)).thenReturn(null);

        when(toolRegistry.getToolsForIntent(AgentIntent.WELLNESS_QA)).thenReturn(List.of());

        AgentLoopState loopState = new AgentLoopState();
        AgentLoopResult loopResult = AgentLoopResult.normal(
                List.of(new UserMessage("我最近感冒了")), loopState);
        when(loopExecutor.executeToolRounds(any(), any(), any(), any(), any(), any()))
                .thenReturn(loopResult);

        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.empty());

        // When
        agent.execute(1L, 2L, "req-minor", "我最近感冒了");

        // Then: AI 确实被调用（loopExecutor）
        verify(loopExecutor).executeToolRounds(any(), any(), any(), any(), any(), any());
        // intentRouter 不被调用（MINOR_AILMENT 直接使用 WELLNESS_QA）
        verify(intentRouter, never()).route(any());
        // toolRegistry 以 WELLNESS_QA 调用
        verify(toolRegistry).getToolsForIntent(AgentIntent.WELLNESS_QA);
        // structured_data 包含 handoff 信息
        ArgumentCaptor<String> structuredCaptor = ArgumentCaptor.forClass(String.class);
        verify(butlerService).completeAssistantMessage(eq(20L), any(), eq("TEXT"), structuredCaptor.capture());
        assertThat(structuredCaptor.getValue()).contains("handoff").contains("GO_TO_CONSULTATION");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> completedEventCaptor = ArgumentCaptor.forClass(Map.class);
        verify(sseEventPublisher, atLeastOnce()).publishEvent(
                eq("req-minor"), eq("message.completed"), completedEventCaptor.capture());
        assertThat((String) completedEventCaptor.getValue().get("structuredJson"))
                .contains("handoff")
                .contains("GO_TO_CONSULTATION");

        verify(butlerService).updateRequestStatus("req-minor", "COMPLETED");
    }
}
