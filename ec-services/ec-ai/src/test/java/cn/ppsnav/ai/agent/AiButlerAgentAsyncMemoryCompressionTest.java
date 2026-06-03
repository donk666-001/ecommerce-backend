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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerAgentAsyncMemoryCompressionTest {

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
    void execute_schedulesMemoryCompressionWithoutBlockingMainPath() {
        when(safetyGuard.assess("帮我做个养生建议")).thenReturn(RiskLevel.WELLNESS);
        when(intentRouter.route("帮我做个养生建议")).thenReturn(AgentIntent.WELLNESS_QA);

        AiButlerMessage userMessage = new AiButlerMessage();
        userMessage.setId(1L);
        when(butlerService.saveUserMessage(2L, "req-async", "帮我做个养生建议"))
                .thenReturn(userMessage);

        AiButlerMessage placeholder = new AiButlerMessage();
        placeholder.setId(9L);
        when(butlerService.createAssistantMessagePlaceholder(2L, "req-async"))
                .thenReturn(placeholder);

        MemoryContext memoryContext = new MemoryContext(2L, false, null, null, List.of());
        when(memoryContextService.assemble(2L)).thenReturn(memoryContext);
        when(memoryContextService.formatSummaryForPrompt(memoryContext)).thenReturn(null);
        when(toolRegistry.getToolsForIntent(AgentIntent.WELLNESS_QA)).thenReturn(List.of());
        when(loopExecutor.executeToolRounds(any(), any(), any(), any(), any(), any()))
                .thenReturn(AgentLoopResult.normal(
                        List.of(new UserMessage("帮我做个养生建议")),
                        new AgentLoopState()));
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.empty());

        agent.execute(1L, 2L, "req-async", "帮我做个养生建议");

        verify(memoryCompressor).scheduleCompressIfNeeded(2L);
        verify(memoryCompressor, never()).compressIfNeeded(any());
        verify(memoryContextService).assemble(2L);
        verify(loopExecutor).executeToolRounds(any(), any(), any(), any(), eq(1L), eq("req-async"));
    }
}
