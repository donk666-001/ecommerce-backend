package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.ProductCategory;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 商品类别视图对象
 */
@Data
@Accessors(chain = true)
public class ProductCategoryVO {

    /**
     * 类别ID
     */
    private Long id;

    /**
     * 类别名称
     */
    private String name;

    /**
     * 类别描述
     */
    private String description;

    /**
     * 排序权重
     */
    private Integer sortOrder;

    /**
     * 状态：1=启用, 0=禁用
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

    public ProductCategoryVO() {
    }

    public ProductCategoryVO(ProductCategory category) {
        this.id = category.getId();
        this.name = category.getName();
        this.description = category.getDescription();
        this.sortOrder = category.getSortOrder();
        this.status = category.getStatus();
        this.createdAt = category.getCreatedAt();
        this.updatedAt = category.getUpdatedAt();
    }
}
