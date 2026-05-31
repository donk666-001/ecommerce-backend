package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.OrderRefundMapper;
import cn.ppsnav.product.model.dto.RefundApplyDTO;
import cn.ppsnav.product.model.dto.RefundAuditDTO;
import cn.ppsnav.product.model.entity.Order;
import cn.ppsnav.product.model.entity.OrderRefund;
import cn.ppsnav.product.model.vo.OrderRefundVO;
import cn.ppsnav.product.service.OrderRefundService;
import cn.ppsnav.product.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 退款业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderRefundServiceImpl extends ServiceImpl<OrderRefundMapper, OrderRefund> implements OrderRefundService {

    private final OrderService orderService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderRefundVO applyRefund(Long orderId, Long userId, RefundApplyDTO dto) {
        log.info("用户申请退款，订单ID：{}，用户ID：{}", orderId, userId);

        // 1. 验证订单是否存在且属于当前用户
        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此订单");
        }

        // 2. 只有已付款的订单可以申请退款
        if (order.getStatus() != 1 && order.getStatus() != 2) {
            throw new BusinessException(400, "只有已付款或已发货的订单可以申请退款");
        }

        // 3. 检查是否已有进行中的退款申请
        long count = lambdaQuery()
                .eq(OrderRefund::getOrderId, orderId)
                .in(OrderRefund::getStatus, 0, 1, 2) // 申请中、审核通过、退款中
                .isNull(OrderRefund::getDeletedAt)
                .count();
        if (count > 0) {
            throw new BusinessException(400, "该订单已有进行中的退款申请");
        }

        // 4. 验证退款金额
        if (dto.getRefundAmount().compareTo(order.getPayAmount()) > 0) {
            throw new BusinessException(400, "退款金额不能超过实付金额");
        }

        // 5. 生成退款单号
        String refundNo = generateRefundNo();

        // 6. 创建退款申请
        OrderRefund refund = new OrderRefund()
                .setRefundNo(refundNo)
                .setOrderId(orderId)
                .setUserId(userId)
                .setRefundType(dto.getRefundType())
                .setRefundAmount(dto.getRefundAmount())
                .setReason(dto.getReason())
                .setDescription(dto.getDescription())
                .setStatus(0); // 申请中

        save(refund);

        // 7. 同步更新订单状态为"退款中"
        orderService.lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 5) // 退款中
                .update();

        log.info("退款申请成功，退款单号：{}，订单状态更新为退款中", refundNo);
        return new OrderRefundVO(refund);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditRefund(Long refundId, Long adminId, RefundAuditDTO dto) {
        log.info("管理员审核退款，退款ID：{}，管理员ID：{}", refundId, adminId);

        // 1. 查询退款申请
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }

        // 2. 只有申请中的退款可以审核
        if (refund.getStatus() != 0) {
            throw new BusinessException(400, "只有申请中的退款可以审核");
        }

        // 3. 更新退款状态
        LocalDateTime now = LocalDateTime.now();
        boolean updated = lambdaUpdate()
                .eq(OrderRefund::getId, refundId)
                .set(OrderRefund::getStatus, dto.getApproved() ? 1 : 4) // 1=审核通过, 4=已拒绝
                .set(OrderRefund::getAuditorId, adminId)
                .set(OrderRefund::getAuditTime, now)
                .set(OrderRefund::getAuditRemark, dto.getRemark())
                .update();

        if (!updated) {
            throw new BusinessException(500, "审核失败");
        }

        // 4. 如果审核通过，模拟退款流程（实际应调用支付接口）
        if (dto.getApproved()) {
            // 这里可以集成支付系统的退款接口
            // 暂时直接标记为已完成
            lambdaUpdate()
                    .eq(OrderRefund::getId, refundId)
                    .set(OrderRefund::getStatus, 3) // 已完成
                    .set(OrderRefund::getCompleteTime, now)
                    .update();

            // 同步更新订单状态为"已退款"
            orderService.lambdaUpdate()
                    .eq(Order::getId, refund.getOrderId())
                    .set(Order::getStatus, 6) // 已退款
                    .update();

            log.info("退款审核通过，已自动完成退款，订单状态更新为已退款");
        } else {
            log.info("退款审核拒绝");
        }
    }

    @Override
    public OrderRefundVO getRefundDetail(Long refundId) {
        log.info("查询退款详情，退款ID：{}", refundId);

        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }

        return new OrderRefundVO(refund);
    }

    @Override
    public OrderRefundVO getRefundByRefundNo(String refundNo) {
        log.info("根据退款单号查询退款，退款单号：{}", refundNo);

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
        log.info("分页查询用户退款列表，用户ID：{}", userId);

        Page<OrderRefund> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getUserId, userId)
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);

        if (status != null) {
            wrapper.eq(OrderRefund::getStatus, status);
        }

        Page<OrderRefund> result = page(pageParam, wrapper);

        // 转换为 VO
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<OrderRefundVO> voList = result.getRecords().stream()
                .map(OrderRefundVO::new)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public Page<OrderRefundVO> listAllRefunds(Integer status, int page, int size) {
        log.info("分页查询所有退款列表（管理员）");

        Page<OrderRefund> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);

        if (status != null) {
            wrapper.eq(OrderRefund::getStatus, status);
        }

        Page<OrderRefund> result = page(pageParam, wrapper);

        // 转换为 VO
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<OrderRefundVO> voList = result.getRecords().stream()
                .map(OrderRefundVO::new)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelRefund(Long refundId, Long userId) {
        log.info("用户取消退款申请，退款ID：{}，用户ID：{}", refundId, userId);

        // 1. 查询退款申请
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) {
            throw new BusinessException(404, "退款申请不存在");
        }

        // 2. 验证归属
        if (!refund.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此退款申请");
        }

        // 3. 只有申请中的退款可以取消
        if (refund.getStatus() != 0) {
            throw new BusinessException(400, "只有申请中的退款可以取消");
        }

        // 4. 软删除
        boolean updated = lambdaUpdate()
                .eq(OrderRefund::getId, refundId)
                .set(OrderRefund::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "取消失败");
        }

        // 5. 恢复订单状态为"已付款"
        orderService.lambdaUpdate()
                .eq(Order::getId, refund.getOrderId())
                .set(Order::getStatus, 1) // 已付款
                .update();

        log.info("退款申请取消成功，订单状态恢复为已付款");
    }

    /**
     * 生成退款单号：REF + 时间戳 + 随机数
     */
    private String generateRefundNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = (int) (Math.random() * 9000) + 1000;
        return "REF" + timestamp + random;
    }
}
