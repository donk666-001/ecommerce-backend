package cn.ppsnav.ai.agent;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.ai.agent.memory.AgentMemoryContextService;
import cn.ppsnav.ai.agent.memory.MemoryContext;
import cn.ppsnav.ai.agent.memory.RollingMemoryCompressor;
import cn.ppsnav.ai.agent.router.AgentIntent;
import cn.ppsnav.ai.agent.router.AiIntentRouter;
import cn.ppsnav.ai.agent.safety.AiSafetyGuard;
import cn.ppsnav.ai.agent.safety.RiskLevel;
import cn.ppsnav.ai.agent.tool.AiToolRegistry;
import cn.ppsnav.ai.agent.tool.impl.ConsultTransferTool;
import cn.ppsnav.ai.agent.loop.ControlledAgentLoopExecutor;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.monitor.AgentTokenMonitor;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.ai.stream.SseEventPublisher;
import cn.ppsnav.common.core.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
class AiButlerAgentDirectIntentPrefetchTest {

    @Mock AiSafetyGuard safetyGuard;
    @Mock AiIntentRouter intentRouter;
    @Mock AgentMemoryContextService memoryContextService;
    @Mock RollingMemoryCompressor memoryCompressor;
    @Mock AiToolRegistry toolRegistry;
    @Mock ContentFeignClient contentFeignClient;
    @Mock ConsultTransferTool consultTransferTool;
    @Mock SseEventPublisher sseEventPublisher;
    @Mock AiButlerService butlerService;
    @Mock ChatModel chatModel;
    @Mock AgentTokenMonitor tokenMonitor;

    private AiButlerAgent agent;

    @BeforeEach
    void setUp() {
        agent = new AiButlerAgent(
                safetyGuard,
                intentRouter,
                memoryContextService,
                memoryCompressor,
                toolRegistry,
                contentFeignClient,
                consultTransferTool,
                new ControlledAgentLoopExecutor(tokenMonitor),
                sseEventPublisher,
                butlerService,
                chatModel,
                new ObjectMapper());
    }

    @Test
    void sleepAnalysis_prefetchesMonthlyContextAndSkipsPlanningCall() {
        when(safetyGuard.assess("帮我分析最近30天睡眠")).thenReturn(RiskLevel.WELLNESS);
        when(intentRouter.route("帮我分析最近30天睡眠")).thenReturn(AgentIntent.SLEEP_ANALYSIS);
        when(toolRegistry.getToolsForIntent(AgentIntent.SLEEP_ANALYSIS)).thenReturn(List.of());
        stubCommonConversation("req-sleep", "帮我分析最近30天睡眠");

        UserProfileDTO profile = new UserProfileDTO();
        profile.setUserId(1L);
        profile.setSolarTerm("小满");
        when(contentFeignClient.getUserProfile(1L)).thenReturn(Result.success(profile));

        SleepSummaryDTO sleepSummary = new SleepSummaryDTO();
        sleepSummary.setUserId(1L);
        sleepSummary.setDays(30);
        sleepSummary.setCoveredDays(7);
        when(contentFeignClient.getSleepSummary(1L, 30)).thenReturn(Result.success(sleepSummary));

        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.empty());

        agent.execute(1L, 2L, "req-sleep", "帮我分析最近30天睡眠");

        verify(contentFeignClient).getUserProfile(1L);
        verify(contentFeignClient).getSleepSummary(1L, 30);
        verify(chatModel, never()).call(any(Prompt.class));
        verify(butlerService).updateRequestStatus("req-sleep", "COMPLETED");
    }

    @Test
    void planGeneration_prefetchesMonthlyContextAndSkipsPlanningCall() {
        when(safetyGuard.assess("给我一份本月养生计划")).thenReturn(RiskLevel.WELLNESS);
        when(intentRouter.route("给我一份本月养生计划")).thenReturn(AgentIntent.PLAN_GENERATION);
        when(toolRegistry.getToolsForIntent(AgentIntent.PLAN_GENERATION)).thenReturn(List.of());
        stubCommonConversation("req-plan", "给我一份本月养生计划");

        UserProfileDTO profile = new UserProfileDTO();
        profile.setUserId(1L);
        profile.setConstitution("平和体质");
        when(contentFeignClient.getUserProfile(1L)).thenReturn(Result.success(profile));

        SleepSummaryDTO sleepSummary = new SleepSummaryDTO();
        sleepSummary.setUserId(1L);
        sleepSummary.setDays(30);
        sleepSummary.setCoveredDays(30);
        when(contentFeignClient.getSleepSummary(1L, 30)).thenReturn(Result.success(sleepSummary));

        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.empty());

        agent.execute(1L, 2L, "req-plan", "给我一份本月养生计划");

        verify(contentFeignClient).getUserProfile(1L);
        verify(contentFeignClient).getSleepSummary(1L, 30);
        verify(chatModel, never()).call(any(Prompt.class));
        verify(butlerService).updateRequestStatus("req-plan", "COMPLETED");
    }

    private void stubCommonConversation(String requestId, String message) {
        AiButlerMessage userMessage = new AiButlerMessage();
        userMessage.setId(1L);
        when(butlerService.saveUserMessage(2L, requestId, message)).thenReturn(userMessage);

        AiButlerMessage placeholder = new AiButlerMessage();
        placeholder.setId(9L);
        when(butlerService.createAssistantMessagePlaceholder(2L, requestId)).thenReturn(placeholder);

        MemoryContext memoryContext = new MemoryContext(2L, false, null, null, List.of());
        when(memoryContextService.assemble(2L)).thenReturn(memoryContext);
        when(memoryContextService.formatSummaryForPrompt(memoryContext)).thenReturn(null);
    }
}
