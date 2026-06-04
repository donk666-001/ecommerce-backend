package cn.ppsnav.order.controller;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.model.dto.CreateOrderDTO;
import cn.ppsnav.order.model.dto.OrderQueryDTO;
import cn.ppsnav.order.model.vo.OrderVO;
import cn.ppsnav.order.service.OrderService;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 订单控制器
 */
@Slf4j
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "订单", description = "订单管理接口")
public class OrderController {

    private final OrderService orderService;

    /**
     * 从 SecurityContext 中获取当前登录用户ID
     */
    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BusinessException(401, "用户未认证");
        }
        try {
            log.info("Security 授权对象：{}，权限列表：{}", authentication.getPrincipal(), authentication.getAuthorities());
            return Long.parseLong(authentication.getPrincipal().toString());
        } catch (NumberFormatException e) {
            log.error("用户ID格式错误：{}", authentication.getPrincipal());
            throw new BusinessException(401, "用户认证信息无效");
        }
    }

    @PostMapping
    @Operation(summary = "创建订单", description = "从购物车选中商品创建订单")
    public Result<OrderVO> createOrder(@Valid @RequestBody CreateOrderDTO dto) {
        log.info("接收到创建订单请求");
        Long userId = getAuthenticatedUserId();
        OrderVO vo = orderService.createOrder(userId, dto);
        return Result.success(vo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询订单详情", description = "根据订单ID查询订单详细信息")
    @SentinelResource(
            value = "getOrderDetail",
            blockHandler = "handleGetOrderDetailBlock",
            fallback = "handleGetOrderDetailFallback"
    )
    public Result<OrderVO> getOrderDetail(@PathVariable Long id) {
        log.info("接收到查询订单详情请求，订单ID：{}", id);
        Long userId = getAuthenticatedUserId();
        OrderVO vo = orderService.getOrderDetail(userId, id);
        return Result.success(vo);
    }

    @GetMapping("/no/{orderNo}")
    @Operation(summary = "根据订单号查询", description = "根据订单号查询订单详细信息")
    public Result<OrderVO> getOrderByOrderNo(@PathVariable String orderNo) {
        log.info("接收到根据订单号查询请求，订单号：{}", orderNo);
        Long userId = getAuthenticatedUserId();
        OrderVO vo = orderService.getOrderByOrderNo(userId, orderNo);
        return Result.success(vo);
    }

    @GetMapping
    @Operation(summary = "分页查询订单列表", description = "支持按状态筛选，按创建时间降序排列")
    @SentinelResource(
            value = "listOrders",
            blockHandler = "handleListOrdersBlock",
            fallback = "handleListOrdersFallback"
    )
    public Result<Page<OrderVO>> listOrders(OrderQueryDTO query) {
        log.info("接收到分页查询订单列表请求");
        Long userId = getAuthenticatedUserId();
        Page<OrderVO> result = orderService.listOrders(userId, query);
        return Result.success(result);
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "取消订单", description = "取消待付款的订单")
    public Result<Void> cancelOrder(@PathVariable Long id, @RequestParam(required = false) String reason) {
        log.info("接收到取消订单请求，订单ID：{}", id);
        Long userId = getAuthenticatedUserId();
        orderService.cancelOrder(userId, id, reason);
        return Result.success();
    }

    @PutMapping("/{id}/confirm")
    @Operation(summary = "确认收货", description = "确认已发货的订单")
    public Result<Void> confirmReceipt(@PathVariable Long id) {
        log.info("接收到确认收货请求，订单ID：{}", id);
        Long userId = getAuthenticatedUserId();
        orderService.confirmReceipt(userId, id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除订单", description = "删除已取消或已完成的订单")
    public Result<Void> deleteOrder(@PathVariable Long id) {
        log.info("接收到删除订单请求，订单ID：{}", id);
        Long userId = getAuthenticatedUserId();
        orderService.deleteOrder(userId, id);
        return Result.success();
    }

    @RequestMapping(value = "/{id}/pay", method = {RequestMethod.PUT, RequestMethod.POST})
    @Operation(summary = "支付订单", description = "模拟支付成功并创建支付流水")
    public Result<Void> pay(@PathVariable Long id,
                            @RequestBody(required = false) Map<String, Integer> body,
                            @RequestParam(required = false) Integer paymentType) {
        log.info("接收到支付订单请求，订单ID：{}", id);
        Long userId = getAuthenticatedUserId();
        Integer resolvedPaymentType = paymentType != null
                ? paymentType
                : (body == null ? 1 : body.getOrDefault("paymentType", 1));
        orderService.pay(userId, id, resolvedPaymentType);
        return Result.success();
    }

    @PostMapping("/internal/{orderNo}/paid")
    @Operation(summary = "标记订单已支付", description = "支付服务回调调用，内部接口")
    public Result<OrderVO> markPaid(@PathVariable String orderNo,
                                    @RequestParam(required = false) String alipayTradeNo,
                                    @RequestParam(required = false, defaultValue = "2") Integer paymentType) {
        log.info("接收到订单支付回调，订单号：{}", orderNo);
        return Result.success(orderService.markPaid(orderNo, alipayTradeNo, paymentType));
    }

    // ==================== Sentinel 降级处理方法 ====================

    /**
     * 查询订单详情 - 流控降级处理
     */
    public Result<OrderVO> handleGetOrderDetailBlock(Long id, BlockException ex) {
        log.warn("查询订单详情接口被限流: {}", ex.getClass().getSimpleName());
        return new Result<>(429, "系统繁忙，请稍后再试（查询请求过于频繁）", null);
    }

    /**
     * 查询订单详情 - 异常降级处理
     */
    public Result<OrderVO> handleGetOrderDetailFallback(Long id, Throwable ex) {
        log.error("查询订单详情接口异常: {}", ex.getMessage(), ex);
        return new Result<>(500, "订单查询服务暂时不可用，请稍后重试", null);
    }

    /**
     * 分页查询订单列表 - 流控降级处理
     */
    public Result<Page<OrderVO>> handleListOrdersBlock(OrderQueryDTO query, BlockException ex) {
        log.warn("查询订单列表接口被限流: {}", ex.getClass().getSimpleName());
        return new Result<>(429, "系统繁忙，请稍后再试（查询请求过于频繁）", null);
    }

    /**
     * 分页查询订单列表 - 异常降级处理
     */
    public Result<Page<OrderVO>> handleListOrdersFallback(OrderQueryDTO query, Throwable ex) {
        log.error("查询订单列表接口异常: {}", ex.getMessage(), ex);
        return new Result<>(500, "订单列表服务暂时不可用，请稍后重试", null);
    }
}

