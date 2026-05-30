package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.CartMapper;
import cn.ppsnav.product.model.dto.CartDTO;
import cn.ppsnav.product.model.entity.Cart;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.vo.CartItemVO;
import cn.ppsnav.product.model.vo.CartSummaryVO;
import cn.ppsnav.product.service.CartService;
import cn.ppsnav.product.service.ProductService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 购物车业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    private final ProductService productService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO addToCart(Long userId, CartDTO dto) {
        log.info("添加商品到购物车，用户ID：{}，商品ID：{}", userId, dto.getProductId());

        // 验证商品是否存在
        Product product = productService.getById(dto.getProductId());
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        if (product.getStatus() != 1) {
            throw new BusinessException(400, "商品已下架");
        }

        // 检查购物车中是否已存在该商品
        Cart existingCart = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, dto.getProductId())
                .isNull(Cart::getDeletedAt)
                .one();

        if (existingCart != null) {
            // 如果已存在，增加数量
            int newQuantity = existingCart.getQuantity() + dto.getQuantity();
            BigDecimal subtotal = product.getDiscountPrice().multiply(BigDecimal.valueOf(newQuantity));

            lambdaUpdate()
                    .eq(Cart::getId, existingCart.getId())
                    .set(Cart::getQuantity, newQuantity)
                    .set(Cart::getSubtotal, subtotal)
                    .update();

            log.info("购物车中已存在该商品，更新数量为：{}", newQuantity);
            existingCart.setQuantity(newQuantity);
            existingCart.setSubtotal(subtotal);
            return new CartItemVO(existingCart);
        }

        // 创建新的购物车项
        Cart cart = new Cart()
                .setUserId(userId)
                .setProductId(dto.getProductId())
                .setProductName(product.getName())
                .setProductImage(product.getImage())
                .setPrice(product.getDiscountPrice())
                .setQuantity(dto.getQuantity())
                .setSubtotal(product.getDiscountPrice().multiply(BigDecimal.valueOf(dto.getQuantity())))
                .setSelected(1)
                .setStatus(1);

        save(cart);
        log.info("商品添加到购物车成功，购物车ID：{}", cart.getId());

        return new CartItemVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO updateQuantity(Long userId, Long cartId, Integer quantity) {
        log.info("更新购物车数量，用户ID：{}，购物车ID：{}，新数量：{}", userId, cartId, quantity);

        if (quantity < 1) {
            throw new BusinessException(400, "数量至少为1");
        }

        // 查询购物车项
        Cart cart = getCartByIdAndUser(cartId, userId);

        // 验证商品状态
        Product product = productService.getById(cart.getProductId());
        if (product == null || product.getDeletedAt() != null || product.getStatus() != 1) {
            throw new BusinessException(400, "商品已失效");
        }

        // 更新数量和金额
        BigDecimal subtotal = cart.getPrice().multiply(BigDecimal.valueOf(quantity));
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getQuantity, quantity)
                .set(Cart::getSubtotal, subtotal)
                .update();

        if (!updated) {
            throw new BusinessException(500, "更新失败");
        }

        cart.setQuantity(quantity);
        cart.setSubtotal(subtotal);
        return new CartItemVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItem(Long userId, Long cartId) {
        log.info("删除购物车项，用户ID：{}，购物车ID：{}", userId, cartId);

        Cart cart = getCartByIdAndUser(cartId, userId);

        // 软删除
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }

        log.info("购物车项删除成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItems(Long userId, List<Long> cartIds) {
        log.info("批量删除购物车项，用户ID：{}，数量：{}", userId, cartIds.size());

        if (cartIds == null || cartIds.isEmpty()) {
            return;
        }

        // 验证所有购物车项都属于当前用户
        for (Long cartId : cartIds) {
            getCartByIdAndUser(cartId, userId);
        }

        // 批量软删除
        boolean updated = lambdaUpdate()
                .in(Cart::getId, cartIds)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }

        log.info("批量删除购物车项成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCart(Long userId) {
        log.info("清空购物车，用户ID：{}", userId);

        boolean updated = lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "清空失败");
        }

        log.info("购物车清空成功");
    }

    @Override
    public CartSummaryVO getCartSummary(Long userId) {
        log.info("查询购物车汇总，用户ID：{}", userId);

        List<Cart> carts = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list();

        List<CartItemVO> items = carts.stream()
                .map(CartItemVO::new)
                .collect(Collectors.toList());

        // 计算选中商品的总数和总金额
        int totalQuantity = carts.stream()
                .filter(cart -> cart.getSelected() == 1 && cart.getStatus() == 1)
                .mapToInt(Cart::getQuantity)
                .sum();

        BigDecimal totalPrice = carts.stream()
                .filter(cart -> cart.getSelected() == 1 && cart.getStatus() == 1)
                .map(Cart::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CartSummaryVO summary = new CartSummaryVO();
        summary.setItems(items);
        summary.setTotalQuantity(totalQuantity);
        summary.setTotalPrice(totalPrice);
        summary.setItemCount(carts.size());

        return summary;
    }

    @Override
    public List<CartItemVO> getCartItems(Long userId) {
        List<Cart> carts = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list();

        return carts.stream()
                .map(CartItemVO::new)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectCartItem(Long userId, Long cartId, Integer selected) {
        log.info("选中/取消选中购物车项，用户ID：{}，购物车ID：{}，选中状态：{}", userId, cartId, selected);

        getCartByIdAndUser(cartId, userId);

        if (selected != 0 && selected != 1) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }

        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getSelected, selected)
                .update();

        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }

        log.info("购物车项选中状态更新成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectAll(Long userId, Integer selected) {
        log.info("全选/全不选购物车，用户ID：{}，选中状态：{}", userId, selected);

        if (selected != 0 && selected != 1) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }

        boolean updated = lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getSelected, selected)
                .update();

        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }

        log.info("购物车全选状态更新成功");
    }

    /**
     * 根据购物车ID和用户ID查询购物车项，并验证权限
     */
    private Cart getCartByIdAndUser(Long cartId, Long userId) {
        Cart cart = getById(cartId);
        if (cart == null || cart.getDeletedAt() != null) {
            throw new BusinessException(404, "购物车项不存在");
        }
        if (!cart.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此购物车项");
        }
        return cart;
    }
}
