package cn.ppsnav.product.service;

import cn.ppsnav.product.model.entity.ProductCustomerServiceSession;
import cn.ppsnav.product.model.vo.AgentColleagueVO;
import cn.ppsnav.product.model.vo.ProductCsMessageVO;
import cn.ppsnav.product.model.vo.ProductCsSessionListItemVO;
import cn.ppsnav.product.model.vo.ProductCsSessionVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
 * 商品客服会话 Service 接口
 */
public interface ProductCustomerServiceSessionService extends IService<ProductCustomerServiceSession> {

    /**
     * 查询商城侧可咨询客服列表
     * @return 客服列表
     */
    List<AgentColleagueVO> listAgents();

    /**
     * 创建或获取会话（同一用户+商品唯一）
     * @param userId 用户ID
     * @param productId 商品ID
     * @return 会话详情（包含最近50条消息）
     */
    ProductCsSessionVO getOrCreateSession(Long userId, Long productId);

    /**
     * 分页查询当前用户的商品客服会话列表
     * @param userId 用户ID
     * @param status 状态筛选（可选）
     * @param page 页码
     * @param pageSize 每页数量
     * @return 会话列表
     */
    List<ProductCsSessionListItemVO> listSessions(Long userId, String status, int page, int pageSize);

    /**
     * 处理用户消息：存用户消息 → STOMP推送 → 等待客服回复
     * HTTP降级和WebSocket消息处理共用此方法
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param content 消息内容
     * @return 消息响应
     */
    Map<String, Object> processMessage(Long sessionId, Long userId, String content);

    /**
     * 客服回复消息
     * @param sessionId 会话ID
     * @param content 消息内容
     * @return 消息响应
     */
    Map<String, Object> customerServiceReply(Long sessionId, String content);

    /**
     * 关闭会话
     * @param sessionId 会话ID
     * @param userId 用户ID
     */
    void closeSession(Long sessionId, Long userId);

    /**
     * 查询历史消息（游标分页）
     * @param sessionId 会话ID
     * @param before 游标（消息ID，取更早的消息）
     * @param pageSize 每页数量
     * @return 消息列表
     */
    List<ProductCsMessageVO> getHistory(Long sessionId, Long before, int pageSize);
}
