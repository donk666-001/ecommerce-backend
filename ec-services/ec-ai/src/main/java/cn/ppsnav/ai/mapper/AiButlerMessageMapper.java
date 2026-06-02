package cn.ppsnav.ai.mapper;

import cn.ppsnav.ai.model.entity.AiButlerMessage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * AI 管家消息 Mapper
 */
@Mapper
public interface AiButlerMessageMapper extends BaseMapper<AiButlerMessage> {

    /**
     * 查询 coveredMessageId 之后（即尚未压缩）的消息，按 id 升序
     *
     * @param sessionId        会话 ID
     * @param coveredMessageId 已压缩的最大消息 ID（0 表示全部未压缩）
     * @param excludeRecent    排除最近 N 条（用于保留原始消息）
     */
    @Select("""
            SELECT * FROM ai_butler_message
            WHERE session_id = #{sessionId}
              AND id > #{coveredMessageId}
              AND status = 'COMPLETED'
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<AiButlerMessage> selectUncompressedMessages(
            @Param("sessionId") Long sessionId,
            @Param("coveredMessageId") Long coveredMessageId,
            @Param("limit") int limit);

    /**
     * 查询最近 N 条已完成消息（按 id 倒序取，再正序返回）
     */
    @Select("""
            SELECT * FROM (
                SELECT * FROM ai_butler_message
                WHERE session_id = #{sessionId}
                  AND status = 'COMPLETED'
                ORDER BY id DESC
                LIMIT #{n}
            ) t ORDER BY id ASC
            """)
    List<AiButlerMessage> selectRecentMessages(
            @Param("sessionId") Long sessionId,
            @Param("n") int n);
}
