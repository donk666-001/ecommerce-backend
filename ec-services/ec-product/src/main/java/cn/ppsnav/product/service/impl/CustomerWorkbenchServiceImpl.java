package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.CustomerServiceAgentMapper;
import cn.ppsnav.product.mapper.ProductCustomerServiceMessageMapper;
import cn.ppsnav.product.mapper.ProductCustomerServiceSessionMapper;
import cn.ppsnav.product.model.entity.CustomerServiceAgent;
import cn.ppsnav.product.model.entity.ProductCustomerServiceMessage;
import cn.ppsnav.product.model.entity.ProductCustomerServiceSession;
import cn.ppsnav.product.model.enums.AgentRole;
import cn.ppsnav.product.model.enums.AgentStatus;
import cn.ppsnav.product.model.enums.ProductCsSessionStatus;
import cn.ppsnav.product.service.CustomerWorkbenchService;
import cn.ppsnav.product.model.vo.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 客服工作台 Service 实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerWorkbenchServiceImpl implements CustomerWorkbenchService {

    /** 会话 Mapper */
    private final ProductCustomerServiceSessionMapper sessionMapper;
    /** 客服 Mapper */
    private final CustomerServiceAgentMapper agentMapper;
    /** 消息 Mapper */
    private final ProductCustomerServiceMessageMapper messageMapper;
    /** STOMP 推送模板 */
    private final SimpMessagingTemplate messagingTemplate;

    // ==================== 会话列表 ====================

    @Override
    public List<CustomerWorkbenchSessionVO> getSessions(Long agentId) {
        // 通过 userId 找到 agent 实体
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        if (agent == null) {
            return Collections.emptyList();
        }
        // 查询该客服正在进行的会话（CHATTING 状态），按最后消息时间倒序
        List<ProductCustomerServiceSession> sessions = sessionMapper.selectList(
                new LambdaQueryWrapper<ProductCustomerServiceSession>()
                        .eq(ProductCustomerServiceSession::getAgentId, agent.getId())
                        .eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.CHATTING)
                        .orderByDesc(ProductCustomerServiceSession::getLastMessageAt)
        );
        // 构建 VO（含消息历史）
        return sessions.stream()
                .map(s -> buildWorkbenchSession(s, agent))
                .collect(Collectors.toList());
    }

    @Override
    public CustomerWorkbenchSessionVO getSessionDetail(Long agentId, String sessionId) {
        // 通过 userId 找到 agent
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        // 查询会话
        ProductCustomerServiceSession session = sessionMapper.selectById(Long.parseLong(sessionId));
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        return buildWorkbenchSession(session, agent);
    }

    // ==================== 消息发送 ====================

    @Override
    public boolean sendMessage(String sessionId, Long agentId, String message) {
        Long sessionIdLong = Long.parseLong(sessionId);
        // 查询会话
        ProductCustomerServiceSession session = sessionMapper.selectById(sessionIdLong);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        // 查询客服
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        if (agent == null) {
            throw new BusinessException(404, "客服不存在");
        }

        // 保存消息到数据库
        ProductCustomerServiceMessage msg = new ProductCustomerServiceMessage();
        msg.setSessionId(sessionIdLong);
        msg.setSenderType("customer_service");
        msg.setSenderId(agent.getId());
        msg.setContentType("text");
        msg.setContent(message);
        messageMapper.insert(msg);

        // 更新会话最后消息时间
        session.setLastMessageAt(LocalDateTime.now());
        sessionMapper.updateById(session);

        // STOMP 推送新消息给用户（广播到会话 topic，与 ec-consult 保持一致）
        Map<String, Object> pushData = new HashMap<>();
        pushData.put("event", "new_message");
        pushData.put("sessionId", sessionIdLong);
        pushData.put("senderType", "customer_service");
        pushData.put("content", message);
        pushData.put("timestamp", msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : LocalDateTime.now().toString());
        messagingTemplate.convertAndSend(
                "/topic/product-cs/session/" + sessionIdLong,
                (Object) pushData
        );

        log.info("客服 {} 发送消息到会话 {}: {}", agentId, sessionId, message);
        return true;
    }

    // ==================== 结束会话 ====================

    @Override
    public boolean endSession(String sessionId, Long agentId) {
        Long sessionIdLong = Long.parseLong(sessionId);
        // 查询会话
        ProductCustomerServiceSession session = sessionMapper.selectById(sessionIdLong);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        // 查询客服（可能为 null，容错处理）
        CustomerServiceAgent agent = findAgentByUserId(agentId);

        // 更新会话状态为 CLOSED
        session.setStatus(ProductCsSessionStatus.CLOSED);
        session.setClosedBy("customer_service");
        session.setClosedAt(LocalDateTime.now());
        sessionMapper.updateById(session);

        // 更新客服统计数据
        if (agent != null) {
            agent.setCurrentSessions(Math.max(0, agent.getCurrentSessions() - 1));
            agent.setTodayServed(agent.getTodayServed() + 1);
            agentMapper.updateById(agent);
        }

        // STOMP 推送 session_closed 给用户
        Map<String, Object> event = new HashMap<>();
        event.put("event", "session_closed");
        event.put("sessionId", sessionIdLong);
        event.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend(
                "/topic/product-cs/session/" + sessionIdLong,
                (Object) event
        );

        log.info("客服 {} 结束会话 {}", agentId, sessionId);
        return true;
    }

    // ==================== 转接会话（保持原有逻辑）====================

    @Override
    public boolean transferSession(String sessionId, Long agentId, Long targetAgentId, String note) {
        log.info("客服 {} 转接会话 {} 给客服 {}, 备注: {}", agentId, sessionId, targetAgentId, note);
        // TODO: 转接逻辑
        return true;
    }

    // ==================== 排队队列 ====================

    @Override
    public List<QueuedCustomerVO> getQueueList() {
        // 查询所有状态为 WAITING 的会话，按创建时间正序排列
        List<ProductCustomerServiceSession> waitingSessions = sessionMapper.selectList(
                new LambdaQueryWrapper<ProductCustomerServiceSession>()
                        .eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.WAITING)
                        .orderByAsc(ProductCustomerServiceSession::getCreatedAt)
        );

        return IntStream.range(0, waitingSessions.size()).mapToObj(i -> {
            ProductCustomerServiceSession s = waitingSessions.get(i);
            QueuedCustomerVO vo = new QueuedCustomerVO();
            vo.setSessionId(s.getId());
            vo.setQueueNum(i + 1);
            vo.setCustName("用户 " + s.getUserId());
            vo.setSource("商品 · " + s.getProductId());
            vo.setSourceTag("product");

            // 查询该会话用户发送的第一条消息
            ProductCustomerServiceMessage firstMsg = messageMapper.selectOne(
                    new LambdaQueryWrapper<ProductCustomerServiceMessage>()
                            .eq(ProductCustomerServiceMessage::getSessionId, s.getId())
                            .eq(ProductCustomerServiceMessage::getSenderType, "user")
                            .orderByAsc(ProductCustomerServiceMessage::getId)
                            .last("LIMIT 1")
            );
            vo.setFirstMsg(firstMsg != null ? firstMsg.getContent() : "");

            // 计算等待时长
            long elapsedSeconds = Duration.between(s.getCreatedAt(), LocalDateTime.now()).getSeconds();
            long minutes = elapsedSeconds / 60;
            long seconds = elapsedSeconds % 60;
            vo.setWaitTime(String.format("%d:%02d", minutes, seconds));
            vo.setRoleType("presale");
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public boolean acceptFromQueue(Integer queueNum, Long agentId) {
        log.info("客服 {} 接入排队客户 #{}", agentId, queueNum);
        // 查询 WAITING 会话，取第 queueNum 条
        List<ProductCustomerServiceSession> waitingSessions = sessionMapper.selectList(
                new LambdaQueryWrapper<ProductCustomerServiceSession>()
                        .eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.WAITING)
                        .orderByAsc(ProductCustomerServiceSession::getCreatedAt)
        );
        if (queueNum == null || queueNum < 1 || queueNum > waitingSessions.size()) {
            throw new BusinessException(400, "队列号不合法");
        }
        ProductCustomerServiceSession session = waitingSessions.get(queueNum - 1);
        return acceptSession(session.getId(), agentId);
    }

    // ==================== 接入指定会话 ====================

    @Override
    public boolean acceptSession(Long sessionId, Long agentId) {
        // 查找客服
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        if (agent == null) {
            throw new BusinessException(404, "客服不存在");
        }
        // 查询会话并校验状态
        ProductCustomerServiceSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (session.getStatus() != ProductCsSessionStatus.WAITING) {
            throw new BusinessException(400, "会话状态不正确，无法接入");
        }

        // 更新会话状态为 CHATTING，写入接待客服 ID
        session.setStatus(ProductCsSessionStatus.CHATTING);
        session.setAgentId(agent.getId());
        sessionMapper.updateById(session);

        // 更新客服当前接待数
        agent.setCurrentSessions(agent.getCurrentSessions() + 1);
        agentMapper.updateById(agent);

        // STOMP 推送 agent_joined 通知用户客服已接入
        Map<String, Object> event = new HashMap<>();
        event.put("event", "agent_joined");
        event.put("sessionId", sessionId);
        event.put("agentName", agent.getAgentName());
        event.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend(
                "/topic/product-cs/session/" + sessionId,
                (Object) event
        );

        log.info("客服 {} 接入会话 {}", agentId, sessionId);
        return true;
    }

    // ==================== 历史会话 ====================

    @Override
    public Map<String, Object> getHistorySessions(Long agentId, int page, int pageSize,
                                                   String custName, String startDate, String endDate) {
        // 查找客服
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        if (agent == null) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("records", Collections.emptyList());
            empty.put("total", 0);
            return empty;
        }

        // 查询该客服的已关闭会话，按关闭时间倒序
        LambdaQueryWrapper<ProductCustomerServiceSession> wrapper =
                new LambdaQueryWrapper<ProductCustomerServiceSession>()
                        .eq(ProductCustomerServiceSession::getAgentId, agent.getId())
                        .eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.CLOSED)
                        .orderByDesc(ProductCustomerServiceSession::getClosedAt);

        List<ProductCustomerServiceSession> allRecords = sessionMapper.selectList(wrapper);

        // 手动分页
        int total = allRecords.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<ProductCustomerServiceSession> pageRecords =
                fromIndex < total ? allRecords.subList(fromIndex, toIndex) : Collections.emptyList();

        // 构建历史会话 VO
        List<HistorySessionVO> historyList = pageRecords.stream().map(s -> {
            HistorySessionVO h = new HistorySessionVO();
            h.setSessionId(s.getId().toString());
            h.setCustName("用户 " + s.getUserId());
            h.setAgentName(agent.getAgentName());
            h.setStartTime(s.getCreatedAt() != null
                    ? s.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : "");
            // 计算会话时长
            long durationSeconds = s.getClosedAt() != null && s.getCreatedAt() != null
                    ? Duration.between(s.getCreatedAt(), s.getClosedAt()).getSeconds() : 0;
            h.setDuration(String.format("%d:%02d", durationSeconds / 60, durationSeconds % 60));
            // 统计消息数
            long msgCount = messageMapper.selectCount(
                    new LambdaQueryWrapper<ProductCustomerServiceMessage>()
                            .eq(ProductCustomerServiceMessage::getSessionId, s.getId())
            );
            h.setMsgCount((int) msgCount);
            h.setRating("满意");
            h.setEndReason("manual");
            return h;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("records", historyList);
        result.put("total", total);
        return result;
    }

    // ==================== 统计数据 ====================

    @Override
    public CustomerStatsVO getStats(Long agentId) {
        CustomerServiceAgent agent = findAgentByUserId(agentId);
        CustomerStatsVO stats = new CustomerStatsVO();

        if (agent != null) {
            stats.setCurrentSessions(agent.getCurrentSessions());
            stats.setMaxSessions(agent.getMaxSessions());
            stats.setTodayServed(agent.getTodayServed());
            stats.setTodayMessages(agent.getTodayMessages());
            stats.setAvgFirstResponse(
                    agent.getAvgFirstResponse() != null ? agent.getAvgFirstResponse() : BigDecimal.ZERO);
            // 实时统计排队数
            long queueCount = sessionMapper.selectCount(
                    new LambdaQueryWrapper<ProductCustomerServiceSession>()
                            .eq(ProductCustomerServiceSession::getStatus, ProductCsSessionStatus.WAITING)
            );
            stats.setQueueCount((int) queueCount);
        } else {
            // agent 未找到时返回默认值
            stats.setCurrentSessions(0);
            stats.setMaxSessions(5);
            stats.setQueueCount(0);
            stats.setTodayServed(0);
            stats.setTodayMessages(0);
            stats.setAvgFirstResponse(BigDecimal.ZERO);
        }
        return stats;
    }

    // ==================== 同事列表（保持原有实现）====================

    @Override
    public List<AgentColleagueVO> getColleagues() {
        return agentMapper.selectList(new LambdaQueryWrapper<CustomerServiceAgent>())
                .stream()
                .sorted(Comparator.comparingInt(this::agentStatusOrder)
                        .thenComparing(CustomerServiceAgent::getId))
                .map(this::buildAgentVO)
                .collect(Collectors.toList());
    }

    // ==================== 更新状态（保持原有实现）====================

    @Override
    public boolean updateStatus(Long agentId, String status) {
        log.info("更新客服 {} 状态为 {}", agentId, status);
        AgentStatus nextStatus;
        try {
            nextStatus = AgentStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessException(400, "客服状态不合法");
        }

        CustomerServiceAgent agent = agentMapper.selectOne(
                new LambdaQueryWrapper<CustomerServiceAgent>()
                        .eq(CustomerServiceAgent::getUserId, agentId)
                        .last("LIMIT 1"));
        if (agent == null) {
            throw new BusinessException(404, "客服不存在");
        }
        agent.setStatus(nextStatus);
        return agentMapper.updateById(agent) > 0;
    }

    // ==================== 搜索商品（保持原有实现）====================

    @Override
    public List<Map<String, Object>> searchProducts(String keyword) {
        List<Map<String, Object>> products = new ArrayList<>();

        Map<String, Object> p1 = new HashMap<>();
        p1.put("id", "p1");
        p1.put("name", "枸杞红枣茶");
        p1.put("icon", "🍵");
        p1.put("price", 38);
        p1.put("desc", "滋阴补血");
        products.add(p1);

        Map<String, Object> p2 = new HashMap<>();
        p2.put("id", "p2");
        p2.put("name", "四物汤药膳包");
        p2.put("icon", "🌿");
        p2.put("price", 48);
        p2.put("desc", "调理气血");
        products.add(p2);

        Map<String, Object> p3 = new HashMap<>();
        p3.put("id", "p3");
        p3.put("name", "当归生姜羊肉汤");
        p3.put("icon", "🥘");
        p3.put("price", 68);
        p3.put("desc", "温补阳气");
        products.add(p3);

        if (keyword == null || keyword.isEmpty()) {
            return products;
        }

        return products.stream()
                .filter(p -> ((String) p.get("name")).contains(keyword))
                .collect(Collectors.toList());
    }

    // ==================== 查询订单（保持原有实现）====================

    @Override
    public List<Map<String, Object>> searchOrders(String keyword) {
        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> o1 = new HashMap<>();
        o1.put("id", "YYG20260525008");
        o1.put("custName", "云栖之客");
        o1.put("amount", 128);
        o1.put("status", "运输中");
        o1.put("date", "2026-05-25");
        orders.add(o1);

        Map<String, Object> o2 = new HashMap<>();
        o2.put("id", "YYG20260524012");
        o2.put("custName", "清风明月");
        o2.put("amount", 86);
        o2.put("status", "已签收");
        o2.put("date", "2026-05-24");
        orders.add(o2);

        if (keyword == null || keyword.isEmpty()) {
            return orders;
        }

        return orders.stream()
                .filter(o -> ((String) o.get("id")).contains(keyword) ||
                             ((String) o.get("custName")).contains(keyword))
                .collect(Collectors.toList());
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 通过 userId 查找客服实体
     *
     * @param userId 用户 ID（即请求头 X-User-Id）
     * @return CustomerServiceAgent，不存在时返回 null
     */
    private CustomerServiceAgent findAgentByUserId(Long userId) {
        return agentMapper.selectOne(
                new LambdaQueryWrapper<CustomerServiceAgent>()
                        .eq(CustomerServiceAgent::getUserId, userId)
                        .last("LIMIT 1")
        );
    }

    /**
     * 构建客服工作台会话 VO，包含最近 50 条消息
     *
     * @param session 会话实体
     * @param agent   当前客服（可为 null）
     * @return CustomerWorkbenchSessionVO
     */
    private CustomerWorkbenchSessionVO buildWorkbenchSession(
            ProductCustomerServiceSession session, CustomerServiceAgent agent) {
        CustomerWorkbenchSessionVO vo = new CustomerWorkbenchSessionVO();
        vo.setId(session.getId().toString());
        vo.setCustId(session.getUserId());
        vo.setCustName("用户 " + session.getUserId());
        // 用 userId % 10 作为简单头像标识
        vo.setAvatar(String.valueOf(session.getUserId() % 10));
        vo.setSource("商品 · " + session.getProductId());
        vo.setSourceTag("product");
        vo.setStartedAt(session.getCreatedAt());
        vo.setUnread(0);

        // 查询最后一条消息内容
        ProductCustomerServiceMessage lastMsg = messageMapper.selectOne(
                new LambdaQueryWrapper<ProductCustomerServiceMessage>()
                        .eq(ProductCustomerServiceMessage::getSessionId, session.getId())
                        .orderByDesc(ProductCustomerServiceMessage::getId)
                        .last("LIMIT 1")
        );
        vo.setLastMsg(lastMsg != null ? lastMsg.getContent() : "");

        // 无用户服务时置空客户画像字段
        vo.setCustTags(Collections.emptyList());
        vo.setCustCity("");
        vo.setCustReg("");
        vo.setCustSpent("¥0");
        vo.setCustOrderCount(0);
        vo.setCustCart(Collections.emptyList());
        vo.setCartTotal(0.0);

        // 查询最近 50 条消息，按 ID 正序排列后构建 VO
        List<ProductCustomerServiceMessage> msgs = messageMapper.selectList(
                new LambdaQueryWrapper<ProductCustomerServiceMessage>()
                        .eq(ProductCustomerServiceMessage::getSessionId, session.getId())
                        .orderByDesc(ProductCustomerServiceMessage::getId)
                        .last("LIMIT 50")
        );
        List<CustomerWorkbenchMessageVO> messageVOs = msgs.stream()
                .sorted(Comparator.comparing(ProductCustomerServiceMessage::getId))
                .map(m -> {
                    CustomerWorkbenchMessageVO mvo = new CustomerWorkbenchMessageVO();
                    // 将数据库 senderType 映射为前端约定的 from 字段
                    String from;
                    if ("system".equals(m.getSenderType())) {
                        from = "sys";
                    } else if ("user".equals(m.getSenderType())) {
                        from = "customer";
                    } else {
                        from = "me";
                    }
                    mvo.setFrom(from);
                    mvo.setText(m.getContent());
                    mvo.setTime(m.getCreatedAt() != null
                            ? String.format("%02d:%02d",
                            m.getCreatedAt().getHour(),
                            m.getCreatedAt().getMinute()) : "");
                    return mvo;
                }).collect(Collectors.toList());
        vo.setMessages(messageVOs);

        return vo;
    }

    /**
     * 客服状态排序权重（ONLINE=0, BREAK=1, 其他=2）
     */
    private int agentStatusOrder(CustomerServiceAgent agent) {
        AgentStatus status = agent.getStatus();
        if (status == AgentStatus.ONLINE) return 0;
        if (status == AgentStatus.BREAK) return 1;
        return 2;
    }

    /**
     * 将客服实体构建为同事列表 VO
     */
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

    /** AgentRole 枚举转前端字符串 */
    private String toClientRole(AgentRole role) {
        return role == AgentRole.AFTERSALE ? "aftersale" : "presale";
    }

    /** AgentStatus 枚举转前端字符串 */
    private String toClientStatus(AgentStatus status) {
        if (status == AgentStatus.ONLINE) return "online";
        if (status == AgentStatus.BREAK) return "break";
        return "off";
    }
}
