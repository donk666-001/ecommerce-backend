package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 商品类别创建/更新 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "商品类别创建/更新请求")
public class ProductCategoryDTO {

    @NotBlank(message = "类别名称不能为空")
    @Schema(description = "类别名称", example = "养生茶饮", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "类别描述", example = "各类养生茶包、花草茶")
    private String description;

    @Schema(description = "排序权重（数值越小越靠前）", example = "1")
    private Integer sortOrder = 0;

    @Schema(description = "状态：1=启用, 0=禁用", example = "1")
    private Integer status = 1;
}
