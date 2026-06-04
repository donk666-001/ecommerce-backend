package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.product.client.ProductInternalClient;
import cn.ppsnav.api.product.dto.ProductBasicDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.mapper.CartMapper;
import cn.ppsnav.order.model.dto.CartDTO;
import cn.ppsnav.order.model.entity.Cart;
import cn.ppsnav.order.model.vo.CartItemVO;
import cn.ppsnav.order.model.vo.CartSummaryVO;
import cn.ppsnav.order.service.CartService;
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
 * 购物车业务实现类。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    private final ProductInternalClient productInternalClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO addToCart(Long userId, CartDTO dto) {
        log.info("添加商品到购物车，用户ID：{}，商品ID：{}", userId, dto.getProductId());

        ProductBasicDTO product = getAvailableProduct(dto.getProductId());

        Cart existingCart = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, dto.getProductId())
                .isNull(Cart::getDeletedAt)
                .one();

        if (existingCart != null) {
            int newQuantity = existingCart.getQuantity() + dto.getQuantity();
            BigDecimal subtotal = product.getDiscountPrice().multiply(BigDecimal.valueOf(newQuantity));
            lambdaUpdate()
                    .eq(Cart::getId, existingCart.getId())
                    .set(Cart::getQuantity, newQuantity)
                    .set(Cart::getSubtotal, subtotal)
                    .update();

            existingCart.setQuantity(newQuantity);
            existingCart.setSubtotal(subtotal);
            return new CartItemVO(existingCart);
        }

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

        if (quantity == null || quantity < 1) {
            throw new BusinessException(400, "数量至少为1");
        }

        Cart cart = getCartByIdAndUser(cartId, userId);
        getAvailableProduct(cart.getProductId());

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

        getCartByIdAndUser(cartId, userId);
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItems(Long userId, List<Long> cartIds) {
        if (cartIds == null || cartIds.isEmpty()) {
            return;
        }

        for (Long cartId : cartIds) {
            getCartByIdAndUser(cartId, userId);
        }

        boolean updated = lambdaUpdate()
                .in(Cart::getId, cartIds)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCart(Long userId) {
        lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();
    }

    @Override
    public CartSummaryVO getCartSummary(Long userId) {
        List<Cart> carts = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list();

        List<CartItemVO> items = carts.stream()
                .map(CartItemVO::new)
                .collect(Collectors.toList());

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
        return lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list()
                .stream()
                .map(CartItemVO::new)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectCartItem(Long userId, Long cartId, Integer selected) {
        getCartByIdAndUser(cartId, userId);
        if (selected == null || (selected != 0 && selected != 1)) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }

        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getSelected, selected)
                .update();

        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectAll(Long userId, Integer selected) {
        if (selected == null || (selected != 0 && selected != 1)) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }

        lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getSelected, selected)
                .update();
    }

    private ProductBasicDTO getAvailableProduct(Long productId) {
        Result<ProductBasicDTO> productResult = productInternalClient.getProduct(productId);
        if (!productResult.isSuccess() || productResult.getData() == null) {
            throw new BusinessException(404, "商品不存在");
        }

        ProductBasicDTO product = productResult.getData();
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BusinessException(400, "商品已下架");
        }
        return product;
    }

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
