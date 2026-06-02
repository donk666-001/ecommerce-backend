package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentMemoryContextServiceTest {

    @Mock AiButlerSessionMemoryMapper sessionMemoryMapper;
    @Mock AiButlerMessageMapper messageMapper;

    private AgentMemoryContextService service;

    @BeforeEach
    void setUp() {
        service = new AgentMemoryContextService(sessionMemoryMapper, messageMapper, new ObjectMapper());
        ReflectionTestUtils.setField(service, "keepRecent", 6);
    }

    @Test
    void assemble_noMemory_hasSummaryFalseAndRecentEmpty() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);
        when(messageMapper.selectRecentMessages(1L, 6)).thenReturn(List.of());

        MemoryContext ctx = service.assemble(1L);

        assertThat(ctx.isHasSummary()).isFalse();
        assertThat(ctx.getSummary()).isNull();
        assertThat(ctx.getRecentMessages()).isEmpty();
        assertThat(ctx.getSessionId()).isEqualTo(1L);
    }

    @Test
    void assemble_withValidSummaryJson_parsesSummaryCorrectly() {
        AiButlerSessionMemory memory = new AiButlerSessionMemory();
        memory.setSummaryJson(
                "{\"summaryText\":\"用户想了解睡眠优化\"," +
                "\"goals\":[\"提高睡眠质量\"]," +
                "\"decisions\":[],\"userConstraints\":[]," +
                "\"dataConclusions\":[],\"artifactRefs\":[],\"pendingTopics\":[]}");
        when(sessionMemoryMapper.selectBySessionId(2L)).thenReturn(memory);
        when(messageMapper.selectRecentMessages(2L, 6)).thenReturn(List.of());

        MemoryContext ctx = service.assemble(2L);

        assertThat(ctx.isHasSummary()).isTrue();
        assertThat(ctx.getSummary()).isNotNull();
        assertThat(ctx.getSummary().getSummaryText()).isEqualTo("用户想了解睡眠优化");
        assertThat(ctx.getSummary().getGoals()).containsExactly("提高睡眠质量");
    }

    @Test
    void assemble_withInvalidSummaryJson_gracefullyHandles() {
        AiButlerSessionMemory memory = new AiButlerSessionMemory();
        memory.setSummaryJson("invalid-json{{{");
        when(sessionMemoryMapper.selectBySessionId(3L)).thenReturn(memory);
        when(messageMapper.selectRecentMessages(3L, 6)).thenReturn(List.of());

        // 不应抛异常，JSON 解析失败时 summary 为 null
        MemoryContext ctx = service.assemble(3L);
        assertThat(ctx.isHasSummary()).isFalse();
    }

    @Test
    void assemble_includesRecentMessages() {
        when(sessionMemoryMapper.selectBySessionId(4L)).thenReturn(null);
        AiButlerMessage msg1 = new AiButlerMessage();
        msg1.setContent("你好");
        AiButlerMessage msg2 = new AiButlerMessage();
        msg2.setContent("帮我分析睡眠");
        when(messageMapper.selectRecentMessages(4L, 6)).thenReturn(List.of(msg1, msg2));

        MemoryContext ctx = service.assemble(4L);
        assertThat(ctx.getRecentMessages()).hasSize(2);
    }

    @Test
    void assemble_messageMapperException_returnsEmptyRecentMessages() {
        when(sessionMemoryMapper.selectBySessionId(5L)).thenReturn(null);
        when(messageMapper.selectRecentMessages(5L, 6))
                .thenThrow(new RuntimeException("DB connection failed"));

        // 不应传播异常
        MemoryContext ctx = service.assemble(5L);
        assertThat(ctx.getRecentMessages()).isEmpty();
    }

    @Test
    void formatSummaryForPrompt_noSummary_returnsNull() {
        MemoryContext ctx = new MemoryContext(1L, false, null, null, List.of());
        assertThat(service.formatSummaryForPrompt(ctx)).isNull();
    }

    @Test
    void formatSummaryForPrompt_nullSummary_returnsNull() {
        MemoryContext ctx = new MemoryContext(1L, true, null, null, List.of());
        assertThat(service.formatSummaryForPrompt(ctx)).isNull();
    }

    @Test
    void formatSummaryForPrompt_withSummary_containsMemoryTags() {
        MemorySummary summary = new MemorySummary();
        summary.setSummaryText("对话概要测试内容");
        summary.setGoals(List.of("养生目标A", "睡眠目标B"));
        summary.setDecisions(List.of("已决定使用温热食材"));
        MemoryContext ctx = new MemoryContext(1L, true, summary, "{}", List.of());

        String prompt = service.formatSummaryForPrompt(ctx);

        assertThat(prompt).isNotNull();
        assertThat(prompt).contains("<memory_summary>");
        assertThat(prompt).contains("</memory_summary>");
        assertThat(prompt).contains("对话概要测试内容");
        assertThat(prompt).contains("养生目标A");
        assertThat(prompt).contains("睡眠目标B");
        assertThat(prompt).contains("已决定使用温热食材");
    }

    @Test
    void formatSummaryForPrompt_emptySummaryText_omitsSummaryTextLine() {
        MemorySummary summary = new MemorySummary();
        summary.setSummaryText("  "); // blank
        summary.setGoals(List.of("目标1"));
        MemoryContext ctx = new MemoryContext(1L, true, summary, "{}", List.of());

        String prompt = service.formatSummaryForPrompt(ctx);
        assertThat(prompt).contains("目标1");
        // blank summaryText 不应出现 "对话概要：" 行
        assertThat(prompt).doesNotContain("对话概要：  ");
    }
}
