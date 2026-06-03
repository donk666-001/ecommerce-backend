package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RollingMemoryCompressorTest {

    @Mock AiButlerSessionMemoryMapper sessionMemoryMapper;
    @Mock AiButlerMessageMapper messageMapper;
    @Mock SessionMemoryService sessionMemoryService;
    @Mock ChatClient summaryChatClient;
    @Mock ChatClient.ChatClientRequestSpec requestSpec;
    @Mock ChatClient.CallResponseSpec callSpec;

    private RollingMemoryCompressor compressor;

    /** 有效的 MemorySummary JSON */
    private static final String VALID_SUMMARY_JSON =
            "{\"summaryText\":\"测试摘要\",\"goals\":[]," +
            "\"decisions\":[],\"userConstraints\":[]," +
            "\"dataConclusions\":[],\"artifactRefs\":[],\"pendingTopics\":[]}";

    @BeforeEach
    void setUp() {
        compressor = new RollingMemoryCompressor(
                sessionMemoryMapper, messageMapper,
                sessionMemoryService, new ObjectMapper(), summaryChatClient);
        ReflectionTestUtils.setField(compressor, "compressThreshold", 20);
        ReflectionTestUtils.setField(compressor, "keepRecent", 6);
        ReflectionTestUtils.setField(compressor, "maxSummaryChars", 800);
    }

    @AfterEach
    void tearDown() {
        compressor.shutdownExecutor();
    }

    @Test
    void compressIfNeeded_belowThreshold_skipsCompression() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);
        // 5 条消息，toCompressCount = 5 - 6 < 0 → 不压缩
        when(messageMapper.selectUncompressedMessages(eq(1L), eq(0L), anyInt()))
                .thenReturn(buildMessages(5));

        compressor.compressIfNeeded(1L);

        verifyNoInteractions(summaryChatClient);
        verifyNoInteractions(sessionMemoryService);
    }

    @Test
    void compressIfNeeded_aboveThreshold_triggersCompression() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);
        // 30 条消息：toCompressCount = 30 - 6 = 24 >= 20 阈值
        when(messageMapper.selectUncompressedMessages(eq(1L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        mockChatClientChain(VALID_SUMMARY_JSON);

        compressor.compressIfNeeded(1L);

        verify(sessionMemoryService).saveOrUpdate(eq(1L), anyString(), any(), anyInt());
    }

    @Test
    void compressIfNeeded_modelFails_doesNotThrowAndSkipsSave() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);
        when(messageMapper.selectUncompressedMessages(eq(1L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        when(summaryChatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenThrow(new RuntimeException("模型不可用"));

        assertThatCode(() -> compressor.compressIfNeeded(1L)).doesNotThrowAnyException();
        verifyNoInteractions(sessionMemoryService);
    }

    @Test
    void compressIfNeeded_modelOutputsInvalidJson_skipsSave() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);
        when(messageMapper.selectUncompressedMessages(eq(1L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        mockChatClientChain("not-valid-json");

        assertThatCode(() -> compressor.compressIfNeeded(1L)).doesNotThrowAnyException();
        verifyNoInteractions(sessionMemoryService);
    }

    @Test
    void compressForTokenSaving_forcesCompressionEvenBelowThreshold() {
        when(sessionMemoryMapper.selectBySessionId(2L)).thenReturn(null);
        // 仅 10 条（toCompressCount = 10 - 6 = 4），正常不触发，但 forced=true 强制触发
        when(messageMapper.selectUncompressedMessages(eq(2L), eq(0L), anyInt()))
                .thenReturn(buildMessages(10));
        mockChatClientChain(VALID_SUMMARY_JSON);

        compressor.compressForTokenSaving(2L);

        verify(sessionMemoryService).saveOrUpdate(eq(2L), anyString(), any(), anyInt());
    }

    @Test
    void compressForTokenSaving_modelFails_doesNotThrow() {
        when(sessionMemoryMapper.selectBySessionId(2L)).thenReturn(null);
        when(messageMapper.selectUncompressedMessages(eq(2L), eq(0L), anyInt()))
                .thenReturn(buildMessages(10));
        when(summaryChatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenThrow(new RuntimeException("超时"));

        assertThatCode(() -> compressor.compressForTokenSaving(2L)).doesNotThrowAnyException();
    }

    @Test
    void compressIfNeeded_markdownWrappedJson_extractsAndSaves() {
        when(sessionMemoryMapper.selectBySessionId(3L)).thenReturn(null);
        when(messageMapper.selectUncompressedMessages(eq(3L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        // 模型输出包裹在 markdown 代码块中
        mockChatClientChain("```json\n" + VALID_SUMMARY_JSON + "\n```");

        compressor.compressIfNeeded(3L);

        verify(sessionMemoryService).saveOrUpdate(eq(3L), anyString(), any(), anyInt());
    }

    // ---- 工具方法 ----

    private void mockChatClientChain(String responseContent) {
        when(summaryChatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn(responseContent);
    }

    private List<AiButlerMessage> buildMessages(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> {
                    AiButlerMessage msg = new AiButlerMessage();
                    msg.setId((long) i);
                    msg.setContent("消息内容 " + i);
                    msg.setRole(i % 2 == 0 ? "ASSISTANT" : "USER");
                    msg.setContentType("TEXT");
                    return msg;
                })
                .toList();
    }
}
