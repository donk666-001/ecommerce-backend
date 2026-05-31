package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.ProductCustomerServiceSessionMapper;
import cn.ppsnav.product.model.entity.ProductCustomerServiceSession;
import cn.ppsnav.product.model.enums.ProductCsSessionStatus;
import cn.ppsnav.product.service.CustomerWorkbenchService;
import cn.ppsnav.product.model.vo.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 客服工作台 Service 实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerWorkbenchServiceImpl implements CustomerWorkbenchService {

    private final ProductCustomerServiceSessionMapper sessionMapper;

    @Override
    public List<CustomerWorkbenchSessionVO> getSessions(Long agentId) {
        // TODO: 实际应从数据库查询当前客服的会话
        // 这里返回Mock数据用于测试
        return createMockSessions();
    }

    @Override
    public CustomerWorkbenchSessionVO getSessionDetail(Long agentId, String sessionId) {
        List<CustomerWorkbenchSessionVO> sessions = getSessions(agentId);
        return sessions.stream()
                .filter(s -> s.getId().equals(sessionId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(404, "会话不存在"));
    }

    @Override
    public boolean sendMessage(String sessionId, Long agentId, String message) {
        log.info("客服 {} 发送消息到会话 {}: {}", agentId, sessionId, message);
        // TODO: 实际应保存消息并推送给前端
        return true;
    }

    @Override
    public boolean endSession(String sessionId, Long agentId) {
        log.info("客服 {} 结束会话 {}", agentId, sessionId);
        // TODO: 更新会话状态为CLOSED
        return true;
    }

    @Override
    public boolean transferSession(String sessionId, Long agentId, Long targetAgentId, String note) {
        log.info("客服 {} 转接会话 {} 给客服 {}, 备注: {}", agentId, sessionId, targetAgentId, note);
        // TODO: 转接逻辑
        return true;
    }

    @Override
    public List<QueuedCustomerVO> getQueueList() {
        // TODO: 从数据库查询排队队列
        return createMockQueue();
    }

    @Override
    public boolean acceptFromQueue(Integer queueNum, Long agentId) {
        log.info("客服 {} 接入排队客户 #{}", agentId, queueNum);
        // TODO: 从队列中移除并创建新会话
        return true;
    }

    @Override
    public Map<String, Object> getHistorySessions(Long agentId, int page, int pageSize,
                                                   String custName, String startDate, String endDate) {
        // TODO: 从数据库分页查询历史会话
        List<HistorySessionVO> mockData = createMockHistory();
        
        List<HistorySessionVO> filtered = mockData.stream()
                .filter(s -> custName == null || s.getCustName().contains(custName))
                .collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        
        List<HistorySessionVO> records = filtered.subList(
                Math.max(0, fromIndex), 
                Math.min(toIndex, total)
        );

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        return result;
    }

    @Override
    public CustomerStatsVO getStats(Long agentId) {
        // TODO: 从数据库统计
        CustomerStatsVO stats = new CustomerStatsVO();
        stats.setCurrentSessions(3);
        stats.setMaxSessions(5);
        stats.setQueueCount(2);
        stats.setTodayServed(28);
        stats.setTodayMessages(412);
        stats.setAvgFirstResponse(BigDecimal.valueOf(38.0));
        return stats;
    }

    @Override
    public List<AgentColleagueVO> getColleagues() {
        // TODO: 从数据库查询所有在线客服
        return createMockColleagues();
    }

    @Override
    public boolean updateStatus(Long agentId, String status) {
        log.info("更新客服 {} 状态为 {}", agentId, status);
        // TODO: 更新客服状态
        return true;
    }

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

    // ==================== Mock数据方法 ====================

    private List<CustomerWorkbenchSessionVO> createMockSessions() {
        List<CustomerWorkbenchSessionVO> sessions = new ArrayList<>();

        // 会话1
        CustomerWorkbenchSessionVO s1 = new CustomerWorkbenchSessionVO();
        s1.setId("s1");
        s1.setCustId(1L);
        s1.setCustName("清风明月");
        s1.setAvatar("风");
        s1.setSource("商品 · 枸杞红枣茶");
        s1.setSourceTag("product");
        s1.setStartedAt(LocalDateTime.now().minusMinutes(5));
        s1.setUnread(0);
        s1.setLastMsg("请问这个孕妇可以喝吗？");
        s1.setCustTags(Arrays.asList("气虚体质", "VIP"));
        s1.setCustCity("浙江 · 杭州");
        s1.setCustReg("2024-08-12");
        s1.setCustSpent("¥ 1,286");
        s1.setCustOrderCount(9);
        
        List<CustomerWorkbenchSessionVO.CartItemVO> cart1 = new ArrayList<>();
        CustomerWorkbenchSessionVO.CartItemVO item1 = new CustomerWorkbenchSessionVO.CartItemVO();
        item1.setName("枸杞红枣茶");
        item1.setIcon("🍵");
        item1.setQty(1);
        item1.setPrice(38.0);
        cart1.add(item1);
        s1.setCustCart(cart1);
        s1.setCartTotal(86.0);

        List<CustomerWorkbenchMessageVO> messages1 = new ArrayList<>();
        CustomerWorkbenchMessageVO msg1 = new CustomerWorkbenchMessageVO();
        msg1.setFrom("sys");
        msg1.setText("会话开始 · 10:24");
        msg1.setTime("");
        messages1.add(msg1);
        
        CustomerWorkbenchMessageVO msg2 = new CustomerWorkbenchMessageVO();
        msg2.setFrom("customer");
        msg2.setText("你好客服，我想问一下这款枸杞红枣茶");
        msg2.setTime("10:24");
        messages1.add(msg2);
        
        s1.setMessages(messages1);
        sessions.add(s1);

        // 会话2
        CustomerWorkbenchSessionVO s2 = new CustomerWorkbenchSessionVO();
        s2.setId("s2");
        s2.setCustId(2L);
        s2.setCustName("云栖之客");
        s2.setAvatar("云");
        s2.setSource("订单 · YYG…008");
        s2.setSourceTag("order");
        s2.setStartedAt(LocalDateTime.now().minusMinutes(12));
        s2.setUnread(2);
        s2.setLastMsg("物流好像停了，能帮我查一下吗");
        s2.setCustTags(Arrays.asList("阳虚体质"));
        s2.setCustCity("江苏 · 苏州");
        s2.setCustReg("2024-03-05");
        s2.setCustSpent("¥ 642");
        s2.setCustOrderCount(4);
        s2.setCustCart(new ArrayList<>());
        s2.setCartTotal(0.0);
        s2.setMessages(new ArrayList<>());
        sessions.add(s2);

        return sessions;
    }

    private List<QueuedCustomerVO> createMockQueue() {
        List<QueuedCustomerVO> queue = new ArrayList<>();

        QueuedCustomerVO q1 = new QueuedCustomerVO();
        q1.setQueueNum(1);
        q1.setCustName("山水之间");
        q1.setSource("商品 · 当归生姜羊肉汤");
        q1.setSourceTag("product");
        q1.setFirstMsg("请问这个适合什么体质的人喝？");
        q1.setWaitTime("2:15");
        q1.setRoleType("presale");
        queue.add(q1);

        QueuedCustomerVO q2 = new QueuedCustomerVO();
        q2.setQueueNum(2);
        q2.setCustName("月下独酌");
        q2.setSource("订单 · YYG…012");
        q2.setSourceTag("order");
        q2.setFirstMsg("我的订单什么时候能发货？");
        q2.setWaitTime("1:30");
        q2.setRoleType("aftersale");
        queue.add(q2);

        return queue;
    }

    private List<HistorySessionVO> createMockHistory() {
        List<HistorySessionVO> history = new ArrayList<>();

        HistorySessionVO h1 = new HistorySessionVO();
        h1.setSessionId("h1");
        h1.setCustName("清风明月");
        h1.setAgentName("小翠");
        h1.setStartTime("2026-05-29 10:24");
        h1.setDuration("15:32");
        h1.setMsgCount(28);
        h1.setRating("满意");
        h1.setEndReason("manual");
        history.add(h1);

        HistorySessionVO h2 = new HistorySessionVO();
        h2.setSessionId("h2");
        h2.setCustName("云栖之客");
        h2.setAgentName("阿岚");
        h2.setStartTime("2026-05-29 14:15");
        h2.setDuration("8:45");
        h2.setMsgCount(12);
        h2.setRating("满意");
        h2.setEndReason("manual");
        history.add(h2);

        return history;
    }

    private List<AgentColleagueVO> createMockColleagues() {
        List<AgentColleagueVO> colleagues = new ArrayList<>();

        AgentColleagueVO c1 = new AgentColleagueVO();
        c1.setName("小翠（我）");
        c1.setRole("presale");
        c1.setStatus("online");
        c1.setCurrentLoad(3);
        c1.setMaxLoad(5);
        c1.setTodayServed(28);
        colleagues.add(c1);

        AgentColleagueVO c2 = new AgentColleagueVO();
        c2.setName("阿岚");
        c2.setRole("aftersale");
        c2.setStatus("online");
        c2.setCurrentLoad(2);
        c2.setMaxLoad(5);
        c2.setTodayServed(19);
        colleagues.add(c2);

        AgentColleagueVO c3 = new AgentColleagueVO();
        c3.setName("暮雨");
        c3.setRole("presale");
        c3.setStatus("break");
        c3.setCurrentLoad(0);
        c3.setMaxLoad(5);
        c3.setTodayServed(15);
        colleagues.add(c3);

        return colleagues;
    }
}
