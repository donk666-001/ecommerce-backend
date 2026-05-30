package cn.ppsnav.product.service;

import cn.ppsnav.product.model.dto.CartDTO;
import cn.ppsnav.product.model.entity.Cart;
import cn.ppsnav.product.model.vo.CartItemVO;
import cn.ppsnav.product.model.vo.CartSummaryVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 购物车业务接口
 */
public interface CartService extends IService<Cart> {

    /**
     * 添加商品到购物车
     *
     * @param userId 用户ID
     * @param dto    购物车信息
     * @return 购物车项VO
     */
    CartItemVO addToCart(Long userId, CartDTO dto);

    /**
     * 更新购物车项数量
     *
     * @param userId   用户ID
     * @param cartId   购物车ID
     * @param quantity 新数量
     * @return 购物车项VO
     */
    CartItemVO updateQuantity(Long userId, Long cartId, Integer quantity);

    /**
     * 删除购物车项
     *
     * @param userId 用户ID
     * @param cartId 购物车ID
     */
    void removeCartItem(Long userId, Long cartId);

    /**
     * 批量删除购物车项
     *
     * @param userId   用户ID
     * @param cartIds  购物车ID列表
     */
    void removeCartItems(Long userId, List<Long> cartIds);

    /**
     * 清空购物车
     *
     * @param userId 用户ID
     */
    void clearCart(Long userId);

    /**
     * 查询购物车详情
     *
     * @param userId 用户ID
     * @return 购物车汇总信息
     */
    CartSummaryVO getCartSummary(Long userId);

    /**
     * 获取购物车项列表
     *
     * @param userId 用户ID
     * @return 购物车项列表
     */
    List<CartItemVO> getCartItems(Long userId);

    /**
     * 选中/取消选中购物车项
     *
     * @param userId   用户ID
     * @param cartId   购物车ID
     * @param selected 是否选中（1=选中, 0=未选中）
     */
    void selectCartItem(Long userId, Long cartId, Integer selected);

    /**
     * 全选/全不选购物车
     *
     * @param userId   用户ID
     * @param selected 是否选中（1=选中, 0=未选中）
     */
    void selectAll(Long userId, Integer selected);
}
