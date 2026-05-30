package cn.ppsnav.product.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品实体类
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "product", indexes = {
        @Index(name = "idx_product_name", columnList = "name"),
        @Index(name = "idx_category_id", columnList = "category_id"),
        @Index(name = "idx_price", columnList = "discount_price")
})
@TableName("product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 商品名称
     */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /**
     * 商品图片（Base64编码，使用 LONGTEXT 支持约10MB）
     */
    @Column(name = "image", columnDefinition = "LONGTEXT")
    private String image;

    /**
     * 商品标签（多个标签用逗号分隔）
     */
    @Column(name = "tags", length = 500)
    private String tags;

    /**
     * 原价
     */
    @Column(name = "original_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal originalPrice;

    /**
     * 折扣价
     */
    @Column(name = "discount_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal discountPrice;

    /**
     * 库存数量
     */
    @Column(name = "stock", nullable = false)
    private Integer stock = 0;

    /**
     * 已售数量
     */
    @Column(name = "sold_count", nullable = false)
    private Integer soldCount = 0;

    /**
     * 配送说明
     */
    @Column(name = "delivery_description", length = 1000)
    private String deliveryDescription;

    /**
     * 功效
     */
    @Column(name = "efficacy", length = 2000)
    private String efficacy;

    /**
     * 商品描述
     */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /**
     * 商品类别ID（外键）
     */
    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    /**
     * 商品类别关联（多对一）
     * 由 JPA 负责管理关联关系
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", insertable = false, updatable = false)
    @TableField(exist = false) // MP 忽略复杂关联，交给 JPA 维护
    private ProductCategory category;

    /**
     * 状态：1=上架, 0=下架, 2=售罄
     */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 删除时间（软删除）
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
