package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.payment.client.PaymentInternalClient;
import cn.ppsnav.api.payment.dto.CreateRefundDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.mapper.OrderRefundMapper;
import cn.ppsnav.order.model.dto.RefundApplyDTO;
import cn.ppsnav.order.model.dto.RefundAuditDTO;
import cn.ppsnav.order.model.entity.Order;
import cn.ppsnav.order.model.entity.OrderRefund;
import cn.ppsnav.order.model.vo.OrderRefundVO;
import cn.ppsnav.order.service.OrderRefundService;
import cn.ppsnav.order.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.seata.spring.annotation.GlobalTransactional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * 退款业务实现类。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderRefundServiceImpl extends ServiceImpl<OrderRefundMapper, OrderRefund>
        implements OrderRefundService {

    private final OrderService orderService;
    private final PaymentInternalClient paymentInternalClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderRefundVO applyRefund(Long orderId, Long userId, RefundApplyDTO dto) {
        log.info("用户申请退款，订单ID：{}，用户ID：{}", orderId, userId);

        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此订单");
        }
        if (order.getStatus() != 1 && order.getStatus() != 2) {
            throw new BusinessException(400, "只有已付款或已发货的订单可以申请退款");
        }

        long count = lambdaQuery()
                .eq(OrderRefund::getOrderId, orderId)
                .in(OrderRefund::getStatus, 0, 1, 2)
                .isNull(OrderRefund::getDeletedAt)
                .count();
        if (count > 0) {
            throw new BusinessException(400, "该订单已有进行中的退款申请");
        }

        if (dto.getRefundAmount().compareTo(order.getPayAmount()) > 0) {
            throw new BusinessException(400, "退款金额不能超过实付金额");
        }

        OrderRefund refund = new OrderRefund()
                .setRefundNo(generateRefundNo())
                .setOrderId(orderId)
                .setUserId(userId)
                .setRefundType(dto.getRefundType())
                .setRefundAmount(dto.getRefundAmount())
                .setReason(dto.getReason())
                .setDescription(dto.getDescription())
                .setStatus(0);
        save(refund);

        orderService.lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 5)
                .update();

        return new OrderRefundVO(refund);
    }

    @Override
    @GlobalTransactional(name = "ec-mall-audit-refund", rollbackFor = Exception.class)
    public void auditRefund(Long refundId, Long adminId, RefundAuditDTO dto) {
        log.info("管理员审核退款，退款ID：{}，管理员ID：{}", refundId, adminId);

        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }
        if (refund.getStatus() != 0) {
            throw new BusinessException(400, "只有申请中的退款可以审核");
        }

        LocalDateTime now = LocalDateTime.now();
        if (Boolean.TRUE.equals(dto.getApproved())) {
            lambdaUpdate()
                    .eq(OrderRefund::getId, refundId)
                    .set(OrderRefund::getStatus, 3)
                    .set(OrderRefund::getAuditorId, adminId)
                    .set(OrderRefund::getAuditTime, now)
                    .set(OrderRefund::getAuditRemark, dto.getRemark())
                    .set(OrderRefund::getCompleteTime, now)
                    .update();

            orderService.lambdaUpdate()
                    .eq(Order::getId, refund.getOrderId())
                    .set(Order::getStatus, 6)
                    .update();

            Order order = orderService.getById(refund.getOrderId());
            CreateRefundDTO refundDTO = new CreateRefundDTO();
            refundDTO.setPaymentId(order.getPaymentId() == null ? 0L : order.getPaymentId());
            refundDTO.setOrderId(refund.getOrderId());
            refundDTO.setRefundAmount(refund.getRefundAmount());

            Result<Void> result = paymentInternalClient.createRefund(refundDTO);
            if (!result.isSuccess()) {
                throw new BusinessException(500, "退款流水创建失败");
            }
            log.info("[Seata] 退款流水创建成功，订单ID：{}", refund.getOrderId());
        } else {
            lambdaUpdate()
                    .eq(OrderRefund::getId, refundId)
                    .set(OrderRefund::getStatus, 4)
                    .set(OrderRefund::getAuditorId, adminId)
                    .set(OrderRefund::getAuditTime, now)
                    .set(OrderRefund::getAuditRemark, dto.getRemark())
                    .update();
            log.info("退款审核拒绝，退款ID：{}", refundId);
        }
    }

    @Override
    public OrderRefundVO getRefundDetail(Long refundId) {
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }
        return new OrderRefundVO(refund);
    }

    @Override
    public OrderRefundVO getRefundByRefundNo(String refundNo) {
        OrderRefund refund = lambdaQuery()
                .eq(OrderRefund::getRefundNo, refundNo)
                .isNull(OrderRefund::getDeletedAt)
                .one();
        if (refund == null) {
            throw new BusinessException(404, "退款申请不存在");
        }
        return new OrderRefundVO(refund);
    }

    @Override
    public Page<OrderRefundVO> listUserRefunds(Long userId, Integer status, int page, int size) {
        Page<OrderRefund> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getUserId, userId)
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);
        if (status != null) {
            wrapper.eq(OrderRefund::getStatus, status);
        }

        Page<OrderRefund> result = page(pageParam, wrapper);
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(OrderRefundVO::new).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public Page<OrderRefundVO> listAllRefunds(Integer status, int page, int size) {
        Page<OrderRefund> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);
        if (status != null) {
            wrapper.eq(OrderRefund::getStatus, status);
        }

        Page<OrderRefund> result = page(pageParam, wrapper);
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(OrderRefundVO::new).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelRefund(Long refundId, Long userId) {
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }
        if (!refund.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此退款申请");
        }
        if (refund.getStatus() != 0) {
            throw new BusinessException(400, "只有申请中的退款可以取消");
        }

        lambdaUpdate()
                .eq(OrderRefund::getId, refundId)
                .set(OrderRefund::getDeletedAt, LocalDateTime.now())
                .update();
        orderService.lambdaUpdate()
                .eq(Order::getId, refund.getOrderId())
                .set(Order::getStatus, 1)
                .update();
    }

    private String generateRefundNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = (int) (Math.random() * 9000) + 1000;
        return "REF" + timestamp + random;
    }
}
