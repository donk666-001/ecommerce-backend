package cn.ppsnav.ai.mapper;

import cn.ppsnav.ai.model.entity.AiButlerRequest;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * AI 管家请求 Mapper
 */
@Mapper
public interface AiButlerRequestMapper extends BaseMapper<AiButlerRequest> {

    /**
     * 按 requestId 查询（幂等校验入口）
     */
    @Select("SELECT * FROM ai_butler_request WHERE request_id = #{requestId} LIMIT 1")
    AiButlerRequest selectByRequestId(@Param("requestId") String requestId);

    /**
     * 查询指定会话下处于 RUNNING 状态的请求列表
     */
    @Select("SELECT * FROM ai_butler_request WHERE session_id = #{sessionId} AND status = 'RUNNING'")
    List<AiButlerRequest> selectRunningBySession(@Param("sessionId") Long sessionId);

    /**
     * 查询所有 RUNNING 状态的请求（服务启动恢复时使用）
     */
    @Select("SELECT * FROM ai_butler_request WHERE status = 'RUNNING'")
    List<AiButlerRequest> selectAllRunning();
}
