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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RollingMemoryCompressorAsyncTest {

    private static final String VALID_SUMMARY_JSON =
            "{\"summaryText\":\"test summary\",\"goals\":[]," +
            "\"decisions\":[],\"userConstraints\":[]," +
            "\"dataConclusions\":[],\"artifactRefs\":[],\"pendingTopics\":[]}";

    @Mock AiButlerSessionMemoryMapper sessionMemoryMapper;
    @Mock AiButlerMessageMapper messageMapper;
    @Mock SessionMemoryService sessionMemoryService;
    @Mock ChatClient summaryChatClient;
    @Mock ChatClient.ChatClientRequestSpec requestSpec;
    @Mock ChatClient.CallResponseSpec callSpec;

    private RollingMemoryCompressor compressor;

    @BeforeEach
    void setUp() {
        compressor = new RollingMemoryCompressor(
                sessionMemoryMapper,
                messageMapper,
                sessionMemoryService,
                new ObjectMapper(),
                summaryChatClient);
        ReflectionTestUtils.setField(compressor, "compressThreshold", 20);
        ReflectionTestUtils.setField(compressor, "keepRecent", 6);
        ReflectionTestUtils.setField(compressor, "maxSummaryChars", 800);
    }

    @AfterEach
    void tearDown() {
        compressor.shutdownExecutor();
    }

    @Test
    void scheduleCompressIfNeeded_runsCompressionInBackground() {
        when(sessionMemoryMapper.selectBySessionId(4L)).thenReturn(null);
        when(messageMapper.selectUncompressedMessages(eq(4L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        mockChatClientChain(VALID_SUMMARY_JSON);

        compressor.scheduleCompressIfNeeded(4L);

        verify(sessionMemoryService, timeout(1000))
                .saveOrUpdate(eq(4L), anyString(), any(), anyInt());
    }

    @Test
    void scheduleCompressIfNeeded_deduplicatesSameSessionWhileRunning() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        when(sessionMemoryMapper.selectBySessionId(5L)).thenAnswer(invocation -> {
            started.countDown();
            release.await(1, TimeUnit.SECONDS);
            return null;
        });
        when(messageMapper.selectUncompressedMessages(eq(5L), eq(0L), anyInt()))
                .thenReturn(buildMessages(30));
        mockChatClientChain(VALID_SUMMARY_JSON);

        compressor.scheduleCompressIfNeeded(5L);
        started.await(1, TimeUnit.SECONDS);
        compressor.scheduleCompressIfNeeded(5L);
        release.countDown();

        verify(sessionMemoryMapper, timeout(1000))
                .selectBySessionId(5L);
        verify(sessionMemoryService, timeout(1000))
                .saveOrUpdate(eq(5L), anyString(), any(), anyInt());
    }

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
                    msg.setContent("message " + i);
                    msg.setRole(i % 2 == 0 ? "ASSISTANT" : "USER");
                    msg.setContentType("TEXT");
                    return msg;
                })
                .toList();
    }
}
