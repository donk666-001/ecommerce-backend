package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.Product;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品视图对象
 */
@Data
@Accessors(chain = true)
public class ProductVO {

    /**
     * 商品ID
     */
    private Long id;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品图片（Base64编码）
     */
    private String image;

    /**
     * 商品标签（逗号分隔）
     */
    private String tags;

    /**
     * 原价
     */
    private BigDecimal originalPrice;

    /**
     * 折扣价
     */
    private BigDecimal discountPrice;

    /**
     * 库存数量
     */
    private Integer stock;

    /**
     * 已售数量
     */
    private Integer soldCount;

    /**
     * 配送说明
     */
    private String deliveryDescription;

    /**
     * 功效
     */
    private String efficacy;

    /**
     * 商品描述
     */
    private String description;

    /**
     * 商品类别ID
     */
    private Long categoryId;

    /**
     * 商品类别名称
     */
    private String categoryName;

    /**
     * 状态：1=上架, 0=下架, 2=售罄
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

    public ProductVO() {
    }

    public ProductVO(Product product) {
        this.id = product.getId();
        this.name = product.getName();
        this.image = product.getImage();
        this.tags = product.getTags();
        this.originalPrice = product.getOriginalPrice();
        this.discountPrice = product.getDiscountPrice();
        this.stock = product.getStock();
        this.soldCount = product.getSoldCount();
        this.deliveryDescription = product.getDeliveryDescription();
        this.efficacy = product.getEfficacy();
        this.description = product.getDescription();
        this.categoryId = product.getCategoryId();
        this.status = product.getStatus();
        this.createdAt = product.getCreatedAt();
        this.updatedAt = product.getUpdatedAt();
    }
}
