package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.CustomerServiceAgentMapper;
import cn.ppsnav.product.mapper.ProductCustomerServiceMessageMapper;
import cn.ppsnav.product.mapper.ProductCustomerServiceSessionMapper;
import cn.ppsnav.product.mapper.ProductMapper;
import cn.ppsnav.product.model.entity.CustomerServiceAgent;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.entity.ProductCustomerServiceMessage;
import cn.ppsnav.product.model.entity.ProductCustomerServiceSession;
import cn.ppsnav.product.model.enums.AgentRole;
import cn.ppsnav.product.model.enums.AgentStatus;
import cn.ppsnav.product.model.enums.ProductCsSessionStatus;
import cn.ppsnav.product.model.vo.AgentColleagueVO;
import cn.ppsnav.product.model.vo.ProductCsMessageVO;
import cn.ppsnav.product.model.vo.ProductCsSessionListItemVO;
import cn.ppsnav.product.model.vo.ProductCsSessionVO;
import cn.ppsnav.product.service.ProductCustomerServiceSessionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商品客服会话 Service 实现类
 */
@Service
@RequiredArgsConstructor
public class ProductCustomerServiceSessionServiceImpl 
        extends ServiceImpl<ProductCustomerServiceSessionMapper, ProductCustomerServiceSession>
        implements ProductCustomerServiceSessionService {

    private final ProductCustomerServiceMessageMapper messageMapper;
    private final ProductMapper productMapper;
    private final CustomerServiceAgentMapper agentMapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public List<AgentColleagueVO> listAgents() {
        return agentMapper.selectList(new LambdaQueryWrapper<CustomerServiceAgent>())
                .stream()
                .sorted(Comparator.comparingInt(this::agentStatusOrder)
                        .thenComparing(CustomerServiceAgent::getId))
                .map(this::buildAgentVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProductCsSessionVO getOrCreateSession(Long userId, Long productId) {
        // productId=0 表示通用客服咨询（不绑定具体商品），直接跳过商品校验
        Product product = null;
        if (productId != null && productId > 0) {
            product = productMapper.selectById(productId);
            if (product == null) {
                throw new BusinessException(404, "商品不存在");
            }
        }

        // 查询是否已有会话（同一用户+商品唯一）
        LambdaQueryWrapper<ProductCustomerServiceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCustomerServiceSession::getUserId, userId)
               .eq(ProductCustomerServiceSession::getProductId, productId)
               .ne(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.CLOSED)
               .orderByDesc(ProductCustomerServiceSession::getCreatedAt)
               .last("LIMIT 1");
        
        ProductCustomerServiceSession session = this.getOne(wrapper);
        
        // 如果没有活跃会话，创建新会话
        if (session == null) {
            session = new ProductCustomerServiceSession();
            session.setUserId(userId);
            session.setProductId(productId);
            session.setStatus(ProductCsSessionStatus.WAITING);
            this.save(session);
            
            // 发送系统消息：会话已创建
            sendSystemMessage(session.getId(), "会话已创建，等待客服接入...");
        }

        // 构建返回VO
        return buildSessionVO(session);
    }

    @Override
    public List<ProductCsSessionListItemVO> listSessions(Long userId, String status, int page, int pageSize) {
        LambdaQueryWrapper<ProductCustomerServiceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCustomerServiceSession::getUserId, userId);
        
        if (status != null && !status.isEmpty()) {
            wrapper.eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.valueOf(status));
        }
        
        wrapper.orderByDesc(ProductCustomerServiceSession::getLastMessageAt)
               .orderByDesc(ProductCustomerServiceSession::getCreatedAt);
        
        Page<ProductCustomerServiceSession> pageInfo = new Page<>(page, pageSize);
        Page<ProductCustomerServiceSession> resultPage = this.page(pageInfo, wrapper);
        
        return resultPage.getRecords().stream()
                .map(this::buildSessionListItemVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Map<String, Object> processMessage(Long sessionId, Long userId, String content) {
        // 验证会话
        ProductCustomerServiceSession session = this.getById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作该会话");
        }
        
        if (session.getStatus() == ProductCsSessionStatus.CLOSED) {
            throw new BusinessException(400, "会话已关闭");
        }

        // 保存用户消息
        ProductCustomerServiceMessage message = new ProductCustomerServiceMessage();
        message.setSessionId(sessionId);
        message.setSenderType("user");
        message.setSenderId(userId);
        message.setContentType("text");
        message.setContent(content);
        messageMapper.insert(message);

        // 更新会话的最后消息时间（状态保持不变，不自动改变 WAITING → CHATTING）
        session.setLastMessageAt(LocalDateTime.now());
        this.updateById(session);

        // STOMP 推送给用户（会话共享 topic，与 ec-consult 保持一致）
        Map<String, Object> messageData = new HashMap<>();
        messageData.put("id", message.getId());
        messageData.put("senderType", "user");
        messageData.put("contentType", "text");
        messageData.put("content", content);
        messageData.put("createdAt", message.getCreatedAt());

        messagingTemplate.convertAndSend(
            "/topic/product-cs/session/" + sessionId,
            (Object) messageData
        );

        // 同时推送给客服端：若已有客服接入则推给该客服，否则广播到候队频道
        Map<String, Object> agentPushData = new HashMap<>();
        agentPushData.put("event", "new_message");
        agentPushData.put("sessionId", sessionId);
        agentPushData.put("senderType", "user");
        agentPushData.put("content", content);
        agentPushData.put("timestamp", message.getCreatedAt());

        if (session.getAgentId() != null) {
            // 已有客服接入：查找客服的 userId，以 userId 为频道标识推送（前端用 userId 订阅）
            CustomerServiceAgent agentForPush = agentMapper.selectById(session.getAgentId());
            if (agentForPush != null) {
                messagingTemplate.convertAndSend(
                    "/topic/product-cs/workbench/" + agentForPush.getUserId(),
                    (Object) agentPushData
                );
            }
        } else {
            // 尚无客服接入：广播到排队频道，所有在线客服可见
            messagingTemplate.convertAndSend("/topic/product-cs/queue", (Object) agentPushData);
        }

        // 构建响应
        Map<String, Object> response = new HashMap<>();
        response.put("messageId", message.getId());
        response.put("sessionId", sessionId);
        response.put("status", session.getStatus());
        
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> customerServiceReply(Long sessionId, String content) {
        // 验证会话
        ProductCustomerServiceSession session = this.getById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }

        // 保存客服消息
        ProductCustomerServiceMessage message = new ProductCustomerServiceMessage();
        message.setSessionId(sessionId);
        message.setSenderType("customer_service");
        message.setContentType("text");
        message.setContent(content);
        messageMapper.insert(message);

        // 更新会话状态
        session.setLastMessageAt(LocalDateTime.now());
        if (session.getStatus() == ProductCsSessionStatus.WAITING) {
            session.setStatus(ProductCsSessionStatus.CHATTING);
        }
        this.updateById(session);

        // STOMP推送给用户
        Map<String, Object> messageData = new HashMap<>();
        messageData.put("event", "new_message");
        messageData.put("id", message.getId());
        messageData.put("senderType", "customer_service");
        messageData.put("contentType", "text");
        messageData.put("content", content);
        messageData.put("createdAt", message.getCreatedAt());

        messagingTemplate.convertAndSend(
            "/topic/product-cs/session/" + sessionId,
            (Object) messageData
        );

        // 构建响应
        Map<String, Object> response = new HashMap<>();
        response.put("messageId", message.getId());
        response.put("sessionId", sessionId);
        
        return response;
    }

    @Override
    @Transactional
    public void closeSession(Long sessionId, Long userId) {
        ProductCustomerServiceSession session = this.getById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作该会话");
        }

        session.setStatus(ProductCsSessionStatus.CLOSED);
        session.setClosedBy("user");
        session.setClosedAt(LocalDateTime.now());
        this.updateById(session);

        // 发送系统消息
        sendSystemMessage(sessionId, "会话已关闭");

        // STOMP推送关闭事件
        Map<String, Object> closeEvent = new HashMap<>();
        closeEvent.put("event", "session_closed");
        closeEvent.put("sessionId", sessionId);
        closeEvent.put("timestamp", LocalDateTime.now().toString());

        messagingTemplate.convertAndSend(
            "/topic/product-cs/session/" + sessionId,
            (Object) closeEvent
        );
    }

    @Override
    public List<ProductCsMessageVO> getHistory(Long sessionId, Long before, int pageSize) {
        // 验证会话
        ProductCustomerServiceSession session = this.getById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }

        LambdaQueryWrapper<ProductCustomerServiceMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCustomerServiceMessage::getSessionId, sessionId);
        
        if (before != null) {
            wrapper.lt(ProductCustomerServiceMessage::getId, before);
        }
        
        wrapper.orderByDesc(ProductCustomerServiceMessage::getCreatedAt)
               .orderByDesc(ProductCustomerServiceMessage::getId)
               .last("LIMIT " + pageSize);
        
        List<ProductCustomerServiceMessage> messages = messageMapper.selectList(wrapper);
        
        return messages.stream()
                .map(this::buildMessageVO)
                .collect(Collectors.toList());
    }

    private AgentColleagueVO buildAgentVO(CustomerServiceAgent agent) {
        AgentColleagueVO vo = new AgentColleagueVO();
        vo.setId(agent.getId());
        vo.setUserId(agent.getUserId());
        vo.setName(agent.getAgentName());
        vo.setRole(toClientRole(agent.getRole()));
        vo.setStatus(toClientStatus(agent.getStatus()));
        vo.setCurrentLoad(agent.getCurrentSessions());
        vo.setMaxLoad(agent.getMaxSessions());
        vo.setTodayServed(agent.getTodayServed());
        return vo;
    }

    private int agentStatusOrder(CustomerServiceAgent agent) {
        AgentStatus status = agent.getStatus();
        if (status == AgentStatus.ONLINE) return 0;
        if (status == AgentStatus.BREAK) return 1;
        return 2;
    }

    private String toClientRole(AgentRole role) {
        return role == AgentRole.AFTERSALE ? "aftersale" : "presale";
    }

    private String toClientStatus(AgentStatus status) {
        if (status == AgentStatus.ONLINE) return "online";
        if (status == AgentStatus.BREAK) return "break";
        return "off";
    }

    /**
     * 构建会话详情VO
     */
    private ProductCsSessionVO buildSessionVO(ProductCustomerServiceSession session) {
        ProductCsSessionVO vo = new ProductCsSessionVO();
        vo.setId(session.getId());
        vo.setUserId(session.getUserId());
        vo.setProductId(session.getProductId());
        vo.setStatus(session.getStatus());
        vo.setLastMessageAt(session.getLastMessageAt());
        vo.setCreatedAt(session.getCreatedAt());

        // 获取商品信息
        Product product = productMapper.selectById(session.getProductId());
        if (product != null) {
            vo.setProductName(product.getName());
            vo.setProductImage(product.getImage());
        }

        // 获取最近50条消息
        List<ProductCsMessageVO> messages = getHistory(session.getId(), null, 50);
        vo.setMessages(messages);

        return vo;
    }

    /**
     * 构建会话列表项VO
     */
    private ProductCsSessionListItemVO buildSessionListItemVO(ProductCustomerServiceSession session) {
        ProductCsSessionListItemVO vo = new ProductCsSessionListItemVO();
        vo.setId(session.getId());
        vo.setProductId(session.getProductId());
        vo.setStatus(session.getStatus().name());
        vo.setLastMessageAt(session.getLastMessageAt());
        vo.setCreatedAt(session.getCreatedAt());

        // 获取商品信息
        Product product = productMapper.selectById(session.getProductId());
        if (product != null) {
            vo.setProductName(product.getName());
            vo.setProductImage(product.getImage());
        }

        return vo;
    }

    /**
     * 构建消息VO
     */
    private ProductCsMessageVO buildMessageVO(ProductCustomerServiceMessage message) {
        ProductCsMessageVO vo = new ProductCsMessageVO();
        vo.setId(message.getId());
        vo.setSenderType(message.getSenderType());
        vo.setContentType(message.getContentType());
        vo.setContent(message.getContent());
        vo.setCreatedAt(message.getCreatedAt());
        return vo;
    }

    /**
     * 发送系统消息
     */
    private void sendSystemMessage(Long sessionId, String content) {
        ProductCustomerServiceMessage message = new ProductCustomerServiceMessage();
        message.setSessionId(sessionId);
        message.setSenderType("system");
        message.setContentType("system_event");
        message.setContent(content);
        messageMapper.insert(message);
    }
}
