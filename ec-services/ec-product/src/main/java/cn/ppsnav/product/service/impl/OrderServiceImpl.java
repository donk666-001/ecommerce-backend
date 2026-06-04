package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.OrderItemMapper;
import cn.ppsnav.product.mapper.OrderMapper;
import cn.ppsnav.product.model.dto.CreateOrderDTO;
import cn.ppsnav.product.model.dto.OrderEventMessage;
import cn.ppsnav.product.model.dto.OrderQueryDTO;
import cn.ppsnav.product.model.entity.Cart;
import cn.ppsnav.product.model.entity.Order;
import cn.ppsnav.product.model.entity.OrderItem;
import cn.ppsnav.product.model.vo.OrderItemVO;
import cn.ppsnav.product.model.vo.OrderVO;
import cn.ppsnav.product.mq.producer.OrderLogisticsProducer;
import cn.ppsnav.product.service.CartService;
import cn.ppsnav.product.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单业务实现类
 */
@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final CartService cartService;
    private final OrderItemMapper orderItemMapper;
    private final cn.ppsnav.product.service.OrderLogisticsService logisticsService;
    private final OrderLogisticsProducer orderLogisticsProducer; // ← 新增: MQ 生产者

    public OrderServiceImpl(
            CartService cartService,
            OrderItemMapper orderItemMapper,
            @Lazy cn.ppsnav.product.service.OrderLogisticsService logisticsService,
            OrderLogisticsProducer orderLogisticsProducer) { // ← 新增参数
        this.cartService = cartService;
        this.orderItemMapper = orderItemMapper;
        this.logisticsService = logisticsService;
        this.orderLogisticsProducer = orderLogisticsProducer; // ← 赋值
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        log.info("创建订单，用户ID：{}", userId);

        // 1. 验证购物车项
        if (dto.getCartIds() == null || dto.getCartIds().isEmpty()) {
            throw new BusinessException(400, "购物车项不能为空");
        }

        List<Cart> carts = cartService.lambdaQuery()
                .in(Cart::getId, dto.getCartIds())
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .list();

        if (carts.isEmpty()) {
            throw new BusinessException(400, "购物车项不存在或已被删除");
        }

        // 2. 计算订单金额
        BigDecimal totalAmount = carts.stream()
                .map(Cart::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. 生成订单号
        String orderNo = generateOrderNo();

        // 4. 创建订单
        Order order = new Order()
                .setOrderNo(orderNo)
                .setUserId(userId)
                .setTotalAmount(totalAmount)
                .setPayAmount(totalAmount) // 暂时实付金额等于总金额
                .setFreightAmount(BigDecimal.ZERO)
                .setDiscountAmount(BigDecimal.ZERO)
                .setReceiverName(dto.getReceiverName())
                .setReceiverPhone(dto.getReceiverPhone())
                .setReceiverAddress(dto.getReceiverAddress())
                .setRemark(dto.getRemark())
                .setStatus(0); // 待付款

        save(order);
        log.info("订单创建成功，订单号：{}", orderNo);

        // 5. 创建订单项
        for (Cart cart : carts) {
            OrderItem item = new OrderItem()
                    .setOrderId(order.getId())
                    .setProductId(cart.getProductId())
                    .setProductName(cart.getProductName())
                    .setProductImage(cart.getProductImage())
                    .setPrice(cart.getPrice())
                    .setQuantity(cart.getQuantity())
                    .setSubtotal(cart.getSubtotal());

            orderItemMapper.insert(item);
        }

        // 6. 删除购物车项
        cartService.removeCartItems(userId, dto.getCartIds());

        // 7. 发送 MQ 消息（异步通知其他服务）
        try {
            OrderEventMessage mqMessage = new OrderEventMessage()
                    .setOrderNo(orderNo)
                    .setOrderId(order.getId())
                    .setUserId(userId)
                    .setTotalAmount(totalAmount);
            orderLogisticsProducer.sendOrderCreateEvent(mqMessage);
            log.info("已发送订单创建 MQ 消息，订单号：{}", orderNo);
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，但不影响订单创建，订单号：{}", orderNo, e);
            // MQ 发送失败不影响主流程
        }

        // 8. 返回订单详情
        return buildOrderVO(order);
    }

    @Override
    public OrderVO getOrderDetail(Long userId, Long orderId) {
        log.info("查询订单详情，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);
        return buildOrderVO(order);
    }

    @Override
    public OrderVO getOrderByOrderNo(Long userId, String orderNo) {
        log.info("根据订单号查询订单，用户ID：{}，订单号：{}", userId, orderNo);

        Order order = lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getUserId, userId)
                .isNull(Order::getDeletedAt)
                .one();

        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }

        return buildOrderVO(order);
    }

    @Override
    public Page<OrderVO> listOrders(Long userId, OrderQueryDTO query) {
        log.info("分页查询订单列表，用户ID：{}", userId);

        Page<Order> pageParam = new Page<>(query.getPage(), query.getSize());

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .isNull(Order::getDeletedAt)
                .orderByDesc(Order::getCreatedAt);

        // 状态筛选
        if (query.getStatus() != null) {
            wrapper.eq(Order::getStatus, query.getStatus());
        }

        Page<Order> result = page(pageParam, wrapper);

        // 转换为 VO
        Page<OrderVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<OrderVO> voList = result.getRecords().stream()
                .map(this::buildOrderVO)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long userId, Long orderId, String reason) {
        log.info("取消订单，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);

        // 只有待付款的订单可以取消
        if (order.getStatus() != 0) {
            throw new BusinessException(400, "只有待付款的订单可以取消");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 4) // 已取消
                .set(Order::getCancelTime, LocalDateTime.now())
                .set(Order::getCancelReason, reason)
                .update();

        if (!updated) {
            throw new BusinessException(500, "取消失败");
        }

        log.info("订单取消成功，订单ID：{}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long userId, Long orderId) {
        log.info("确认收货，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);

        // 只有已发货的订单可以确认收货
        if (order.getStatus() != 2) {
            throw new BusinessException(400, "只有已发货的订单可以确认收货");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 3) // 已完成
                .set(Order::getFinishTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }

        // 发送 MQ 消息：订单完成事件
        try {
            OrderEventMessage completeMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo())
                    .setOrderId(orderId)
                    .setUserId(userId)
                    .setStatus(3); // 已完成
            orderLogisticsProducer.sendOrderCompleteEvent(completeMessage);
            log.info("已发送订单完成 MQ 消息，订单号：{}", order.getOrderNo());
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，但不影响确认收货流程，订单号：{}", order.getOrderNo(), e);
        }

        log.info("确认收货成功，订单ID：{}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long userId, Long orderId) {
        log.info("删除订单，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);

        // 只有已取消或已完成的订单可以删除
        if (order.getStatus() != 4 && order.getStatus() != 3) {
            throw new BusinessException(400, "只有已取消或已完成的订单可以删除");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }

        log.info("订单删除成功，订单ID：{}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mockPay(Long userId, Long orderId) {
        log.info("模拟支付，用户ID：{}，订单ID：{}", userId, orderId);
        markPaidInternal(getOrderByIdAndUser(orderId, userId), 1);
        log.info("支付成功，订单ID：{}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO markPaid(String orderNo, String alipayTradeNo, Integer paymentType) {
        log.info("标记订单已支付，订单号：{}，支付宝交易号：{}", orderNo, alipayTradeNo);

        Order order = lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .isNull(Order::getDeletedAt)
                .one();
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }

        if (order.getStatus() != 0) {
            return buildOrderVO(order);
        }

        markPaidInternal(order, paymentType == null ? 2 : paymentType);
        return buildOrderVO(getById(order.getId()));
    }

    private void markPaidInternal(Order order, Integer paymentType) {
        if (order.getStatus() != 0) {
            throw new BusinessException(400, "只有待付款的订单可以支付");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, order.getId())
                .set(Order::getStatus, 1)
                .set(Order::getPaymentType, paymentType)
                .set(Order::getPaymentTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "支付失败");
        }

        try {
            logisticsService.createInitialLogistics(order.getId());
            log.info("支付成功，已自动创建物流记录，订单ID：{}", order.getId());
        } catch (Exception e) {
            log.error("创建物流记录失败，订单ID：{}", order.getId(), e);
        }

        try {
            OrderEventMessage payMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo())
                    .setOrderId(order.getId())
                    .setUserId(order.getUserId())
                    .setPayAmount(order.getPayAmount())
                    .setStatus(1);
            orderLogisticsProducer.sendOrderPayEvent(payMessage);
            log.info("已发送订单支付 MQ 消息，订单号：{}", order.getOrderNo());
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，但不影响支付流程，订单号：{}", order.getOrderNo(), e);
        }
    }

    /**
     * 根据订单ID和用户ID查询订单，并验证权限
     */
    private Order getOrderByIdAndUser(Long orderId, Long userId) {
        Order order = getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问此订单");
        }
        return order;
    }

    /**
     * 构建 OrderVO，包含订单项列表
     */
    private OrderVO buildOrderVO(Order order) {
        OrderVO vo = new OrderVO(order);

        // 查询订单项
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId())
                        .isNull(OrderItem::getDeletedAt)
        );

        List<OrderItemVO> itemVOs = items.stream()
                .map(OrderItemVO::new)
                .collect(Collectors.toList());

        vo.setItems(itemVOs);
        return vo;
    }

    /**
     * 生成订单号：时间戳 + 随机数
     */
    private String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = (int) (Math.random() * 9000) + 1000;
        return "ORD" + timestamp + random;
    }
}
