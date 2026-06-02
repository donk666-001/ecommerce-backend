package cn.ppsnav.ai.mapper;

import cn.ppsnav.ai.model.entity.AiButlerStreamEvent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * AI 管家 SSE 流事件 Mapper
 */
@Mapper
public interface AiButlerStreamEventMapper extends BaseMapper<AiButlerStreamEvent> {

    /**
     * 重放：查询指定请求 afterSeq 之后的事件，按序号升序
     */
    @Select("SELECT * FROM ai_butler_stream_event WHERE request_id = #{requestId} AND event_seq > #{afterSeq} ORDER BY event_seq ASC")
    List<AiButlerStreamEvent> selectAfterSeq(
            @Param("requestId") String requestId,
            @Param("afterSeq") long afterSeq);

    /**
     * 获取指定请求当前最大序号（用于生成下一个序号）
     */
    @Select("SELECT COALESCE(MAX(event_seq), 0) FROM ai_butler_stream_event WHERE request_id = #{requestId}")
    long selectMaxSeq(@Param("requestId") String requestId);
}
