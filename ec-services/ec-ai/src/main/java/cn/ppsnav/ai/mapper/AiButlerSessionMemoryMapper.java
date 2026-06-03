package cn.ppsnav.ai.mapper;

import cn.ppsnav.ai.model.entity.AiButlerSessionMemory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * AI 管家会话记忆 Mapper（L2 滚动摘要）
 */
@Mapper
public interface AiButlerSessionMemoryMapper extends BaseMapper<AiButlerSessionMemory> {

    /**
     * 按 sessionId 查询摘要记录
     */
    @Select("SELECT * FROM ai_butler_session_memory WHERE session_id = #{sessionId} LIMIT 1")
    AiButlerSessionMemory selectBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 原生 SQL 乐观锁更新：WHERE summary_version = #{expectedVersion}。
     * 返回影响行数；0 表示版本冲突。
     * （OptimisticLockerInnerInterceptor 未启用时的替代方案）
     */
    @Update("""
            UPDATE ai_butler_session_memory
            SET summary_json             = #{summaryJson},
                covered_message_id       = #{coveredMessageId},
                compressed_message_count = #{compressedMessageCount},
                summary_version          = summary_version + 1,
                updated_at               = NOW()
            WHERE session_id      = #{sessionId}
              AND summary_version = #{expectedVersion}
            """)
    int updateWithOptimisticLock(
            @Param("sessionId") Long sessionId,
            @Param("summaryJson") String summaryJson,
            @Param("coveredMessageId") Long coveredMessageId,
            @Param("compressedMessageCount") int compressedMessageCount,
            @Param("expectedVersion") Long expectedVersion);
}
