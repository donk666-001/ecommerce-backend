package cn.ppsnav.product.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车汇总视图对象
 */
@Data
@Accessors(chain = true)
public class CartSummaryVO {

    /**
     * 购物车项列表
     */
    private List<CartItemVO> items;

    /**
     * 选中商品总数
     */
    private Integer totalQuantity;

    /**
     * 选中商品总金额
     */
    private BigDecimal totalPrice;

    /**
     * 购物车商品总数量（包含未选中）
     */
    private Integer itemCount;
}
