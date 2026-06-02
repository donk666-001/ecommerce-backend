package cn.ppsnav.ai.agent.memory;

import cn.ppsnav.ai.mapper.AiButlerSessionMemoryMapper;
import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * L2 会话摘要持久化服务。
 * 负责新建或乐观锁更新 ai_butler_session_memory。
 * 失败时保留旧摘要，不阻断主流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionMemoryService {

    private final AiButlerSessionMemoryMapper sessionMemoryMapper;

    /**
     * 查询会话摘要（不存在时返回空）
     */
    public Optional<AiButlerSessionMemory> findBySessionId(Long sessionId) {
        return Optional.ofNullable(sessionMemoryMapper.selectBySessionId(sessionId));
    }

    /**
     * 新建或乐观锁更新会话摘要。
     * 版本冲突时最多重试一次；重试仍失败则静默放弃，不抛异常。
     *
     * @param sessionId        会话 ID
     * @param summaryJson      新摘要 JSON
     * @param coveredMessageId 已压缩到的最大消息 ID
     * @param compressedCount  本轮新增压缩消息数
     */
    public void saveOrUpdate(Long sessionId, String summaryJson, Long coveredMessageId, int compressedCount) {
        AiButlerSessionMemory existing = sessionMemoryMapper.selectBySessionId(sessionId);
        if (existing == null) {
            AiButlerSessionMemory record = new AiButlerSessionMemory();
            record.setSessionId(sessionId);
            record.setSummaryJson(summaryJson);
            record.setCoveredMessageId(coveredMessageId);
            record.setCompressedMessageCount(compressedCount);
            // summaryVersion 默认 0（实体初始值）
            sessionMemoryMapper.insert(record);
            log.debug("创建会话摘要 sessionId={}", sessionId);
        } else {
            int newTotal = existing.getCompressedMessageCount() + compressedCount;
            int rows = sessionMemoryMapper.updateWithOptimisticLock(
                    sessionId, summaryJson, coveredMessageId, newTotal, existing.getSummaryVersion());
            if (rows == 0) {
                // 乐观锁冲突，重新读取后重试一次
                log.warn("摘要乐观锁冲突，重试一次，sessionId={}", sessionId);
                AiButlerSessionMemory fresh = sessionMemoryMapper.selectBySessionId(sessionId);
                if (fresh != null) {
                    int retryTotal = fresh.getCompressedMessageCount() + compressedCount;
                    int retried = sessionMemoryMapper.updateWithOptimisticLock(
                            sessionId, summaryJson, coveredMessageId, retryTotal, fresh.getSummaryVersion());
                    if (retried == 0) {
                        log.warn("摘要乐观锁重试失败，保留旧摘要，sessionId={}", sessionId);
                    }
                }
            }
        }
    }
}
