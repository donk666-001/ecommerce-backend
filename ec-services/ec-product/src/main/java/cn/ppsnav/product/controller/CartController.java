package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.CartDTO;
import cn.ppsnav.product.model.dto.CartQuantityDTO;
import cn.ppsnav.product.model.vo.CartItemVO;
import cn.ppsnav.product.model.vo.CartSummaryVO;
import cn.ppsnav.product.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

/**
 * 购物车控制器
 */
@Slf4j
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
@Tag(name = "购物车", description = "购物车管理接口")
public class CartController {

    private final CartService cartService;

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
    @Operation(summary = "添加商品到购物车", description = "将指定商品添加到购物车，如果已存在则增加数量")
    public Result<CartItemVO> addToCart(@Valid @RequestBody CartDTO dto) {
        log.info("接收到添加商品到购物车请求");
        Long userId = getAuthenticatedUserId();
        CartItemVO vo = cartService.addToCart(userId, dto);
        return Result.success(vo);
    }

    @PutMapping("/{id}/quantity")
    @Operation(summary = "更新购物车项数量", description = "更新指定购物车项的购买数量")
    public Result<CartItemVO> updateQuantity(@PathVariable Long id, @Valid @RequestBody CartQuantityDTO dto) {
        log.info("接收到更新购物车数量请求，购物车ID：{}", id);
        Long userId = getAuthenticatedUserId();
        CartItemVO vo = cartService.updateQuantity(userId, id, dto.getQuantity());
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除购物车项", description = "从购物车中移除指定商品")
    public Result<Void> removeCartItem(@PathVariable Long id) {
        log.info("接收到删除购物车项请求，购物车ID：{}", id);
        Long userId = getAuthenticatedUserId();
        cartService.removeCartItem(userId, id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除购物车项", description = "批量删除多个购物车项")
    public Result<Void> removeCartItems(@RequestParam List<Long> ids) {
        log.info("接收到批量删除购物车项请求，数量：{}", ids.size());
        Long userId = getAuthenticatedUserId();
        cartService.removeCartItems(userId, ids);
        return Result.success();
    }

    @DeleteMapping
    @Operation(summary = "清空购物车", description = "清空当前用户的所有购物车项")
    public Result<Void> clearCart() {
        log.info("接收到清空购物车请求");
        Long userId = getAuthenticatedUserId();
        cartService.clearCart(userId);
        return Result.success();
    }

    @GetMapping
    @Operation(summary = "查询购物车详情", description = "获取当前用户的购物车汇总信息，包含选中商品的总数和总金额")
    public Result<CartSummaryVO> getCartSummary() {
        log.info("接收到查询购物车详情请求");
        Long userId = getAuthenticatedUserId();
        CartSummaryVO vo = cartService.getCartSummary(userId);
        return Result.success(vo);
    }

    @GetMapping("/items")
    @Operation(summary = "获取购物车项列表", description = "获取当前用户的所有购物车项")
    public Result<List<CartItemVO>> getCartItems() {
        log.info("接收到获取购物车项列表请求");
        Long userId = getAuthenticatedUserId();
        List<CartItemVO> voList = cartService.getCartItems(userId);
        return Result.success(voList);
    }

    @PutMapping("/{id}/select")
    @Operation(summary = "选中/取消选中购物车项", description = "设置指定购物车项的选中状态")
    public Result<Void> selectCartItem(@PathVariable Long id, @RequestParam Integer selected) {
        log.info("接收到选中/取消选中购物车项请求，购物车ID：{}，选中状态：{}", id, selected);
        Long userId = getAuthenticatedUserId();
        cartService.selectCartItem(userId, id, selected);
        return Result.success();
    }

    @PutMapping("/select-all")
    @Operation(summary = "全选/全不选购物车", description = "设置所有购物车项的选中状态")
    public Result<Void> selectAll(@RequestParam Integer selected) {
        log.info("接收到全选/全不选购物车请求，选中状态：{}", selected);
        Long userId = getAuthenticatedUserId();
        cartService.selectAll(userId, selected);
        return Result.success();
    }
}
