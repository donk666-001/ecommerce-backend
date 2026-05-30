package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.Cart;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车项视图对象
 */
@Data
@Accessors(chain = true)
public class CartItemVO {

    /**
     * 购物车ID
     */
    private Long id;

    /**
     * 商品ID
     */
    private Long productId;

    /**
     * 商品名称
     */
    private String productName;

    /**
     * 商品图片
     */
    private String productImage;

    /**
     * 商品单价
     */
    private BigDecimal price;

    /**
     * 购买数量
     */
    private Integer quantity;

    /**
     * 小计金额
     */
    private BigDecimal subtotal;

    /**
     * 是否选中：1=选中, 0=未选中
     */
    private Integer selected;

    /**
     * 状态：1=正常, 0=失效
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    public CartItemVO() {
    }

    public CartItemVO(Cart cart) {
        this.id = cart.getId();
        this.productId = cart.getProductId();
        this.productName = cart.getProductName();
        this.productImage = cart.getProductImage();
        this.price = cart.getPrice();
        this.quantity = cart.getQuantity();
        this.subtotal = cart.getSubtotal();
        this.selected = cart.getSelected();
        this.status = cart.getStatus();
        this.createdAt = cart.getCreatedAt();
        this.updatedAt = cart.getUpdatedAt();
    }
}
