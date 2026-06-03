package cn.ppsnav.consult.service;

import cn.ppsnav.consult.model.entity.ConsultSession;
import cn.ppsnav.consult.model.vo.ExpertQueueItemVO;
import cn.ppsnav.consult.model.vo.SessionListItemVO;
import cn.ppsnav.consult.model.vo.SessionVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
 * 咨询会话 Service 接口
 */
public interface ConsultSessionService extends IService<ConsultSession> {

    /** 创建或复用会话，返回会话详情 + 最近 50 条消息 */
    SessionVO getOrCreateSession(Long userId, Long expertId);

    /** 分页查询当前用户会话列表 */
    List<SessionListItemVO> listSessions(Long userId, String status, int page, int pageSize);

    /**
     * 处理用户消息：存用户消息 → 调 AI → 存 AI 消息 → STOMP 推送
     * HTTP 降级和 WebSocket 消息处理共用此方法
     */
    Map<String, Object> processMessage(Long sessionId, Long userId, String content);

    /** 转人工：生成 AI 小结 → 更新状态 → 通知专家 */
    Map<String, Object> transferToHuman(Long sessionId, Long userId);

    /** 关闭会话 */
    void closeSession(Long sessionId, Long userId);

    /**
     * 查询专家接诊队列（HUMAN_PENDING 待接诊 或 HUMAN_CHATTING 咨询中）
     */
    List<ExpertQueueItemVO> listExpertQueue(List<Long> expertIds, String status, int page, int pageSize);

    /**
     * 专家发消息：首次发消息自动将 HUMAN_PENDING → HUMAN_CHATTING，推送 STOMP 帧
     */
    Map<String, Object> expertReply(Long sessionId, List<Long> expertIds, String content);
}
