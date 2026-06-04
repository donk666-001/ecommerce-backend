package cn.ppsnav.product.service;

import cn.ppsnav.product.model.vo.*;

import java.util.List;
import java.util.Map;

/**
 * 客服工作台 Service 接口
 */
public interface CustomerWorkbenchService {

    /**
     * 获取当前客服的会话列表
     */
    List<CustomerWorkbenchSessionVO> getSessions(Long agentId);

    /**
     * 获取单个会话详情
     */
    CustomerWorkbenchSessionVO getSessionDetail(Long agentId, String sessionId);

    /**
     * 发送消息
     */
    boolean sendMessage(String sessionId, Long agentId, String message);

    /**
     * 结束会话
     */
    boolean endSession(String sessionId, Long agentId);

    /**
     * 转接会话
     */
    boolean transferSession(String sessionId, Long agentId, Long targetAgentId, String note);

    /**
     * 获取排队队列
     */
    List<QueuedCustomerVO> getQueueList();

    /**
     * 从队列接入客户
     */
    boolean acceptFromQueue(Integer queueNum, Long agentId);

    /**
     * 客服主动接入指定会话（WAITING → CHATTING）
     */
    boolean acceptSession(Long sessionId, Long agentId);

    /**
     * 获取历史会话（分页）
     */
    Map<String, Object> getHistorySessions(Long agentId, int page, int pageSize, 
                                           String custName, String startDate, String endDate);

    /**
     * 获取客服统计数据
     */
    CustomerStatsVO getStats(Long agentId);

    /**
     * 获取客服同事列表
     */
    List<AgentColleagueVO> getColleagues();

    /**
     * 更新客服状态
     */
    boolean updateStatus(Long agentId, String status);

    /**
     * 搜索商品
     */
    List<Map<String, Object>> searchProducts(String keyword);

    /**
     * 查询订单
     */
    List<Map<String, Object>> searchOrders(String keyword);
}
