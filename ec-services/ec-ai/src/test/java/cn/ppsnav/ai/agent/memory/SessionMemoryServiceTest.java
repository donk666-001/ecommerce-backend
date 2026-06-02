package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionMemoryServiceTest {

    @Mock
    private AiButlerSessionMemoryMapper sessionMemoryMapper;

    private SessionMemoryService service;

    @BeforeEach
    void setUp() {
        service = new SessionMemoryService(sessionMemoryMapper);
    }

    @Test
    void findBySessionId_existingRecord_returnsPresent() {
        AiButlerSessionMemory memory = new AiButlerSessionMemory();
        memory.setSessionId(1L);
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(memory);

        Optional<AiButlerSessionMemory> result = service.findBySessionId(1L);
        assertThat(result).isPresent().contains(memory);
    }

    @Test
    void findBySessionId_notFound_returnsEmpty() {
        when(sessionMemoryMapper.selectBySessionId(99L)).thenReturn(null);
        assertThat(service.findBySessionId(99L)).isEmpty();
    }

    @Test
    void saveOrUpdate_noExistingRecord_insertsNew() {
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(null);

        service.saveOrUpdate(1L, "{\"summaryText\":\"test\"}", 50L, 10);

        verify(sessionMemoryMapper).insert(any(AiButlerSessionMemory.class));
    }

    @Test
    void saveOrUpdate_existingRecord_updatesWithOptimisticLock() {
        AiButlerSessionMemory existing = new AiButlerSessionMemory();
        existing.setSessionId(1L);
        existing.setSummaryVersion(2L);
        existing.setCompressedMessageCount(5);
        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(existing);
        when(sessionMemoryMapper.updateWithOptimisticLock(eq(1L), any(), eq(200L), eq(15), eq(2L)))
                .thenReturn(1);

        service.saveOrUpdate(1L, "{\"new\":\"summary\"}", 200L, 10);

        verify(sessionMemoryMapper).updateWithOptimisticLock(
                eq(1L), eq("{\"new\":\"summary\"}"), eq(200L), eq(15), eq(2L));
    }

    @Test
    void saveOrUpdate_optimisticLockConflict_retriesOnce() {
        AiButlerSessionMemory existing = new AiButlerSessionMemory();
        existing.setSessionId(1L);
        existing.setSummaryVersion(3L);
        existing.setCompressedMessageCount(0);

        AiButlerSessionMemory fresh = new AiButlerSessionMemory();
        fresh.setSessionId(1L);
        fresh.setSummaryVersion(4L);
        fresh.setCompressedMessageCount(0);

        when(sessionMemoryMapper.selectBySessionId(1L))
                .thenReturn(existing)  // 第一次查询
                .thenReturn(fresh);   // 重试查询
        when(sessionMemoryMapper.updateWithOptimisticLock(eq(1L), any(), any(), anyInt(), eq(3L)))
                .thenReturn(0); // 冲突
        when(sessionMemoryMapper.updateWithOptimisticLock(eq(1L), any(), any(), anyInt(), eq(4L)))
                .thenReturn(1); // 重试成功

        service.saveOrUpdate(1L, "{}", 100L, 5);

        // 验证两次尝试
        verify(sessionMemoryMapper, times(2)).updateWithOptimisticLock(eq(1L), any(), any(), anyInt(), any());
    }

    @Test
    void saveOrUpdate_doubleConflict_silentlyAbandons() {
        AiButlerSessionMemory existing = new AiButlerSessionMemory();
        existing.setSessionId(1L);
        existing.setSummaryVersion(3L);
        existing.setCompressedMessageCount(0);

        when(sessionMemoryMapper.selectBySessionId(1L)).thenReturn(existing);
        when(sessionMemoryMapper.updateWithOptimisticLock(any(), any(), any(), anyInt(), any()))
                .thenReturn(0); // 两次都冲突

        // 不应抛异常
        service.saveOrUpdate(1L, "{}", 100L, 5);
    }
}
