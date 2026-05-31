package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.ShipOrderDTO;
import cn.ppsnav.product.model.dto.UpdateLogisticsDTO;
import cn.ppsnav.product.model.vo.OrderLogisticsVO;
import cn.ppsnav.product.service.OrderLogisticsService;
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
 * 物流控制器
 */
@Slf4j
@RestController
@RequestMapping("/logistics")
@RequiredArgsConstructor
@Tag(name = "物流管理", description = "物流信息查询与管理接口")
public class OrderLogisticsController {

    private final OrderLogisticsService logisticsService;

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

    @GetMapping("/order/{orderId}")
    @Operation(summary = "查询订单物流（用户）", description = "用户查询自己订单的物流信息")
    public Result<OrderLogisticsVO> getOrderLogistics(@PathVariable Long orderId) {
        log.info("用户查询订单物流，订单ID：{}", orderId);
        Long userId = getAuthenticatedUserId();
        
        // TODO: 验证订单归属（需要在 OrderService 中添加方法）
        OrderLogisticsVO vo = logisticsService.getOrderLogistics(orderId);
        return Result.success(vo);
    }

    @PutMapping("/order/{orderId}/receipt")
    @Operation(summary = "确认收货（用户）", description = "用户确认已收到商品")
    public Result<Void> confirmReceipt(@PathVariable Long orderId) {
        log.info("用户确认收货，订单ID：{}", orderId);
        Long userId = getAuthenticatedUserId();
        logisticsService.confirmReceipt(orderId, userId);
        return Result.success();
    }

    // ==================== 管理员端接口 ====================

    @PostMapping("/ship/{orderId}")
    @Operation(summary = "发货（管理员）", description = "管理员为订单发货，填写物流信息")
    public Result<OrderLogisticsVO> shipOrder(@PathVariable Long orderId, @Valid @RequestBody ShipOrderDTO dto) {
        log.info("管理员发货，订单ID：{}", orderId);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        OrderLogisticsVO vo = logisticsService.shipOrder(orderId, adminId, dto);
        return Result.success(vo);
    }

    @PutMapping("/{logisticsId}/update")
    @Operation(summary = "更新物流轨迹（管理员）", description = "管理员更新订单的物流轨迹信息")
    public Result<OrderLogisticsVO> updateLogistics(@PathVariable Long logisticsId, @Valid @RequestBody UpdateLogisticsDTO dto) {
        log.info("管理员更新物流轨迹，物流ID：{}", logisticsId);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        OrderLogisticsVO vo = logisticsService.updateLogistics(logisticsId, adminId, dto);
        return Result.success(vo);
    }

    @GetMapping("/tracking/{trackingNo}")
    @Operation(summary = "根据物流单号查询（管理员）", description = "管理员根据物流单号查询物流信息")
    public Result<OrderLogisticsVO> getLogisticsByTrackingNo(@PathVariable String trackingNo) {
        log.info("管理员查询物流信息，物流单号：{}", trackingNo);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        OrderLogisticsVO vo = logisticsService.getLogisticsByTrackingNo(trackingNo);
        return Result.success(vo);
    }

    @GetMapping("/admin/list")
    @Operation(summary = "分页查询所有物流列表（管理员）", 
               description = "管理员分页查询所有订单的物流信息，支持状态、物流单号、物流公司筛选")
    public Result<Page<OrderLogisticsVO>> listAllLogistics(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String trackingNo,
            @RequestParam(required = false) String logisticsCompany,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("管理员分页查询物流列表，状态：{}，物流单号：{}，物流公司：{}，页码：{}，每页条数：{}",
                status, trackingNo, logisticsCompany, page, size);
        Long adminId = getAuthenticatedUserId();
        // TODO: 验证管理员权限
        Page<OrderLogisticsVO> result = logisticsService.listAllLogistics(status, trackingNo, logisticsCompany, page, size);
        return Result.success(result);
    }
}
