package cn.ppsnav.order.controller;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.model.dto.RefundApplyDTO;
import cn.ppsnav.order.model.dto.RefundAuditDTO;
import cn.ppsnav.order.model.vo.OrderRefundVO;
import cn.ppsnav.order.service.OrderRefundService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 退款控制器
 */
@Slf4j
@RestController
@RequestMapping("/refunds")
@RequiredArgsConstructor
@Tag(name = "退款管理", description = "退款申请与管理接口")
public class OrderRefundController {

    private final OrderRefundService refundService;

    /**
     * 从 SecurityContext 中获取当前登录用户ID
     */
    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BusinessException(401, "用户未认证");
        }
        try {
            return Long.parseLong(authentication.getPrincipal().toString());
        } catch (NumberFormatException e) {
            log.error("用户ID格式错误：{}", authentication.getPrincipal());
            throw new BusinessException(401, "用户认证信息无效");
        }
    }

    // ==================== 用户端接口 ====================

    @PostMapping({"/order/{orderId}/apply", "/orders/{orderId}/apply"})
    @Operation(summary = "申请退款（用户）", description = "用户对订单发起退款申请")
    public Result<OrderRefundVO> applyRefund(@PathVariable Long orderId, @Valid @RequestBody RefundApplyDTO dto) {
        log.info("用户申请退款，订单ID：{}", orderId);
        Long userId = getAuthenticatedUserId();
        OrderRefundVO vo = refundService.applyRefund(orderId, userId, dto);
        return Result.success(vo);
    }

    @GetMapping("/{refundId}")
    @Operation(summary = "查询退款详情（用户）", description = "用户查询自己的退款申请详情")
    public Result<OrderRefundVO> getRefundDetail(@PathVariable Long refundId) {
        log.info("用户查询退款详情，退款ID：{}", refundId);
        Long userId = getAuthenticatedUserId();
        OrderRefundVO vo = refundService.getRefundDetail(refundId);
        
        // TODO: 验证退款归属
        if (!vo.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权查看此退款申请");
        }
        
        return Result.success(vo);
    }

    @GetMapping
    @Operation(summary = "查询我的退款列表（用户）", description = "分页查询当前用户的退款申请列表")
    public Result<Page<OrderRefundVO>> listMyRefunds(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("用户查询退款列表");
        Long userId = getAuthenticatedUserId();
        Page<OrderRefundVO> result = refundService.listUserRefunds(userId, status, page, size);
        return Result.success(result);
    }

    @PutMapping("/{refundId}/cancel")
    @Operation(summary = "取消退款申请（用户）", description = "用户取消自己的退款申请")
    public Result<Void> cancelRefund(@PathVariable Long refundId) {
        log.info("用户取消退款申请，退款ID：{}", refundId);
        Long userId = getAuthenticatedUserId();
        refundService.cancelRefund(refundId, userId);
        return Result.success();
    }

    // ==================== 管理员端接口 ====================

    @GetMapping("/all")
    @Operation(summary = "查询所有退款列表（管理员）", description = "管理员分页查询所有退款申请")
    public Result<Page<OrderRefundVO>> listAllRefunds(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("管理员查询所有退款列表");
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        Page<OrderRefundVO> result = refundService.listAllRefunds(status, page, size);
        return Result.success(result);
    }

    @GetMapping("/no/{refundNo}")
    @Operation(summary = "根据退款单号查询（管理员）", description = "管理员根据退款单号查询退款详情")
    public Result<OrderRefundVO> getRefundByRefundNo(@PathVariable String refundNo) {
        log.info("管理员查询退款，退款单号：{}", refundNo);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        OrderRefundVO vo = refundService.getRefundByRefundNo(refundNo);
        return Result.success(vo);
    }

    @RequestMapping(value = "/{refundId}/audit", method = {RequestMethod.PUT, RequestMethod.POST})
    @Operation(summary = "审核退款（管理员）", description = "管理员审核用户的退款申请")
    public Result<Void> auditRefund(@PathVariable Long refundId, @Valid @RequestBody RefundAuditDTO dto) {
        log.info("管理员审核退款，退款ID：{}", refundId);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        refundService.auditRefund(refundId, adminId, dto);
        return Result.success();
    }
}

