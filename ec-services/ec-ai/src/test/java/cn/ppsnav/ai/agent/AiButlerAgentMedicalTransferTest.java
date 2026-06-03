package cn.ppsnav.ai.agent;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.ai.agent.loop.ControlledAgentLoopExecutor;
import cn.ppsnav.ai.agent.memory.AgentMemoryContextService;
import cn.ppsnav.ai.agent.memory.RollingMemoryCompressor;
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
import org.springframework.ai.chat.model.ChatModel;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerAgentMedicalTransferTest {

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

    // ─── MEDICAL：固定文字 + handoff，不调用 ConsultTransferTool ───

    @Test
    void medicalRisk_returnsTextWithHandoffInStructuredData() {
        when(safetyGuard.assess("帮我诊断这个病情")).thenReturn(RiskLevel.MEDICAL);

        AiButlerMessage userMsg = new AiButlerMessage();
        userMsg.setId(11L);
        when(butlerService.saveUserMessage(2L, "req-medical", "帮我诊断这个病情")).thenReturn(userMsg);

        AiButlerMessage placeholder = new AiButlerMessage();
        placeholder.setId(88L);
        when(butlerService.createAssistantMessagePlaceholder(2L, "req-medical")).thenReturn(placeholder);

        agent.execute(1L, 2L, "req-medical", "帮我诊断这个病情");

        // ConsultTransferTool 不再直接调用
        verify(consultTransferTool, never()).transferToConsultation(any());
        // AI 不参与
        verify(intentRouter, never()).route(any());
        verify(loopExecutor, never()).executeToolRounds(any(), any(), any(), any(), any(), any());
        // contentType 改为 TEXT（原 HANDOFF）
        verify(butlerService).completeAssistantMessage(
                eq(88L),
                eq("您的问题涉及专业医疗范围，AI 管家无法给出准确建议。建议前往「名医健康圈」，由专业医师在线解答。"),
                eq("TEXT"),
                any()
        );
        // structured_data 包含 handoff 字段
        @SuppressWarnings("unchecked")
        ArgumentCaptor<String> structuredCaptor = ArgumentCaptor.forClass(String.class);
        verify(butlerService).completeAssistantMessage(eq(88L), any(), any(), structuredCaptor.capture());
        assertThat(structuredCaptor.getValue()).contains("handoff").contains("GO_TO_CONSULTATION");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> completedEventCaptor = ArgumentCaptor.forClass(Map.class);
        verify(sseEventPublisher, atLeastOnce()).publishEvent(
                eq("req-medical"), eq("message.completed"), completedEventCaptor.capture());
        assertThat((String) completedEventCaptor.getValue().get("structuredJson"))
                .contains("handoff")
                .contains("GO_TO_CONSULTATION");

        verify(butlerService).updateRequestStatus("req-medical", "COMPLETED");
    }

    // ─── EMERGENCY：EMERGENCY contentType + 120 卡片 structured_data ───

    @Test
    void emergencyRisk_returnsEmergencyCardContentType() {
        when(safetyGuard.assess("我突然胸痛")).thenReturn(RiskLevel.EMERGENCY);

        AiButlerMessage userMsg = new AiButlerMessage();
        userMsg.setId(1L);
        when(butlerService.saveUserMessage(2L, "req-emg", "我突然胸痛")).thenReturn(userMsg);

        AiButlerMessage placeholder = new AiButlerMessage();
        placeholder.setId(10L);
        when(butlerService.createAssistantMessagePlaceholder(2L, "req-emg")).thenReturn(placeholder);

        agent.execute(1L, 2L, "req-emg", "我突然胸痛");

        // AI 不参与
        verify(intentRouter, never()).route(any());
        verify(loopExecutor, never()).executeToolRounds(any(), any(), any(), any(), any(), any());
        // contentType 为 EMERGENCY，structured_data 包含 CALL_120
        @SuppressWarnings("unchecked")
        ArgumentCaptor<String> structuredCaptor = ArgumentCaptor.forClass(String.class);
        verify(butlerService).completeAssistantMessage(eq(10L), any(), eq("EMERGENCY"), structuredCaptor.capture());
        assertThat(structuredCaptor.getValue()).contains("CALL_120").contains("120");

        verify(butlerService).updateRequestStatus("req-emg", "COMPLETED");
    }
}
