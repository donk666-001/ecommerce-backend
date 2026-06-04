package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.payment.client.PaymentInternalClient;
import cn.ppsnav.api.payment.dto.CreatePaymentDTO;
import cn.ppsnav.api.payment.dto.PaymentDTO;
import cn.ppsnav.api.product.client.ProductInternalClient;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.mapper.OrderItemMapper;
import cn.ppsnav.order.mapper.OrderMapper;
import cn.ppsnav.order.model.dto.CreateOrderDTO;
import cn.ppsnav.order.model.dto.OrderEventMessage;
import cn.ppsnav.order.model.dto.OrderQueryDTO;
import cn.ppsnav.order.model.entity.Cart;
import cn.ppsnav.order.model.entity.Order;
import cn.ppsnav.order.model.entity.OrderItem;
import cn.ppsnav.order.model.vo.OrderItemVO;
import cn.ppsnav.order.model.vo.OrderVO;
import cn.ppsnav.order.mq.producer.OrderLogisticsProducer;
import cn.ppsnav.order.service.CartService;
import cn.ppsnav.order.service.OrderLogisticsService;
import cn.ppsnav.order.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.seata.spring.annotation.GlobalTransactional;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单业务实现类。
 */
@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final CartService cartService;
    private final OrderItemMapper orderItemMapper;
    private final OrderLogisticsService logisticsService;
    private final OrderLogisticsProducer orderLogisticsProducer;
    private final ProductInternalClient productInternalClient;
    private final PaymentInternalClient paymentInternalClient;

    public OrderServiceImpl(
            CartService cartService,
            OrderItemMapper orderItemMapper,
            @Lazy OrderLogisticsService logisticsService,
            OrderLogisticsProducer orderLogisticsProducer,
            ProductInternalClient productInternalClient,
            PaymentInternalClient paymentInternalClient) {
        this.cartService = cartService;
        this.orderItemMapper = orderItemMapper;
        this.logisticsService = logisticsService;
        this.orderLogisticsProducer = orderLogisticsProducer;
        this.productInternalClient = productInternalClient;
        this.paymentInternalClient = paymentInternalClient;
    }

    @Override
    @GlobalTransactional(name = "ec-mall-create-order", rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        log.info("创建订单，用户ID：{}", userId);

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

        carts.stream()
                .collect(Collectors.groupingBy(Cart::getProductId, Collectors.summingInt(Cart::getQuantity)))
                .forEach((productId, quantity) -> {
                    Result<Void> result = productInternalClient.deductStock(productId, quantity);
                    if (!result.isSuccess()) {
                        throw new BusinessException(400, "商品库存不足，无法下单");
                    }
                    log.info("[Seata] 扣减库存成功，商品ID：{}，数量：{}", productId, quantity);
                });

        BigDecimal totalAmount = carts.stream()
                .map(Cart::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String orderNo = generateOrderNo();
        Order order = new Order()
                .setOrderNo(orderNo)
                .setUserId(userId)
                .setTotalAmount(totalAmount)
                .setPayAmount(totalAmount)
                .setFreightAmount(BigDecimal.ZERO)
                .setDiscountAmount(BigDecimal.ZERO)
                .setReceiverName(dto.getReceiverName())
                .setReceiverPhone(dto.getReceiverPhone())
                .setReceiverAddress(dto.getReceiverAddress())
                .setRemark(dto.getRemark())
                .setStatus(0);

        save(order);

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

        cartService.removeCartItems(userId, dto.getCartIds());

        try {
            OrderEventMessage mqMessage = new OrderEventMessage()
                    .setOrderNo(orderNo)
                    .setOrderId(order.getId())
                    .setUserId(userId)
                    .setTotalAmount(totalAmount);
            orderLogisticsProducer.sendOrderCreateEvent(mqMessage);
        } catch (Exception e) {
            log.error("发送订单创建 MQ 消息失败，订单号：{}", orderNo, e);
        }

        log.info("[Seata] 订单创建成功，订单号：{}", orderNo);
        return buildOrderVO(order);
    }

    @Override
    @GlobalTransactional(name = "ec-mall-pay-order", rollbackFor = Exception.class)
    public void pay(Long userId, Long orderId, Integer paymentType) {
        log.info("支付订单，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 0) {
            throw new BusinessException(400, "只有待付款的订单可以支付");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 1)
                .set(Order::getPaymentType, paymentType)
                .set(Order::getPaymentTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "支付失败");
        }

        CreatePaymentDTO paymentDTO = new CreatePaymentDTO();
        paymentDTO.setOrderId(orderId);
        paymentDTO.setOrderNo(order.getOrderNo());
        paymentDTO.setAmount(order.getPayAmount());
        paymentDTO.setPaymentType(paymentType);

        Result<PaymentDTO> payResult = paymentInternalClient.createPayment(paymentDTO);
        if (!payResult.isSuccess() || payResult.getData() == null) {
            throw new BusinessException(500, "支付流水创建失败");
        }

        PaymentDTO payment = payResult.getData();
        lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getPaymentId, payment.getId())
                .update();
        log.info("[Seata] 支付流水创建成功，流水号：{}", payment.getTradeNo());

        createInitialLogisticsQuietly(orderId);
        sendPayMessageQuietly(order, userId);
        log.info("[Seata] 支付成功，订单ID：{}", orderId);
    }

    @Override
    public void mockPay(Long userId, Long orderId) {
        pay(userId, orderId, 1);
    }

    @Override
    public OrderVO getOrderDetail(Long userId, Long orderId) {
        return buildOrderVO(getOrderByIdAndUser(orderId, userId));
    }

    @Override
    public OrderVO getOrderByOrderNo(Long userId, String orderNo) {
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
        Page<Order> pageParam = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .isNull(Order::getDeletedAt)
                .orderByDesc(Order::getCreatedAt);

        if (query.getStatus() != null) {
            wrapper.eq(Order::getStatus, query.getStatus());
        }

        Page<Order> result = page(pageParam, wrapper);
        Page<OrderVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::buildOrderVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long userId, Long orderId, String reason) {
        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 0) {
            throw new BusinessException(400, "只有待付款的订单可以取消");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 4)
                .set(Order::getCancelTime, LocalDateTime.now())
                .set(Order::getCancelReason, reason)
                .update();

        if (!updated) {
            throw new BusinessException(500, "取消失败");
        }

        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
                        .isNull(OrderItem::getDeletedAt));
        for (OrderItem item : items) {
            try {
                productInternalClient.restoreStock(item.getProductId(), item.getQuantity());
            } catch (Exception e) {
                log.error("还原库存失败，商品ID：{}，数量：{}", item.getProductId(), item.getQuantity(), e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long userId, Long orderId) {
        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 2) {
            throw new BusinessException(400, "只有已发货的订单可以确认收货");
        }

        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 3)
                .set(Order::getFinishTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }

        try {
            OrderEventMessage completeMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo())
                    .setOrderId(orderId)
                    .setUserId(userId)
                    .setStatus(3);
            orderLogisticsProducer.sendOrderCompleteEvent(completeMessage);
        } catch (Exception e) {
            log.error("发送订单完成 MQ 消息失败，订单号：{}", order.getOrderNo(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long userId, Long orderId) {
        Order order = getOrderByIdAndUser(orderId, userId);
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

        if (order.getStatus() == 0) {
            markPaidInternal(order, paymentType == null ? 2 : paymentType);
        }

        return buildOrderVO(getById(order.getId()));
    }

    private void markPaidInternal(Order order, Integer paymentType) {
        boolean updated = lambdaUpdate()
                .eq(Order::getId, order.getId())
                .set(Order::getStatus, 1)
                .set(Order::getPaymentType, paymentType)
                .set(Order::getPaymentTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "支付失败");
        }

        createInitialLogisticsQuietly(order.getId());
        sendPayMessageQuietly(order, order.getUserId());
    }

    private void createInitialLogisticsQuietly(Long orderId) {
        try {
            logisticsService.createInitialLogistics(orderId);
        } catch (Exception e) {
            log.error("创建物流记录失败，订单ID：{}", orderId, e);
        }
    }

    private void sendPayMessageQuietly(Order order, Long userId) {
        try {
            OrderEventMessage payMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo())
                    .setOrderId(order.getId())
                    .setUserId(userId)
                    .setPayAmount(order.getPayAmount())
                    .setStatus(1);
            orderLogisticsProducer.sendOrderPayEvent(payMessage);
        } catch (Exception e) {
            log.error("发送订单支付 MQ 消息失败，订单号：{}", order.getOrderNo(), e);
        }
    }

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

    private OrderVO buildOrderVO(Order order) {
        OrderVO vo = new OrderVO(order);
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId())
                        .isNull(OrderItem::getDeletedAt));
        vo.setItems(items.stream().map(OrderItemVO::new).collect(Collectors.toList()));
        return vo;
    }

    private String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = (int) (Math.random() * 9000) + 1000;
        return "ORD" + timestamp + random;
    }
}
