package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 购物车添加/更新 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "购物车添加/更新请求")
public class CartDTO {

    @NotNull(message = "商品ID不能为空")
    @Schema(description = "商品ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long productId;

    @Min(value = 1, message = "购买数量至少为1")
    @Schema(description = "购买数量", example = "2", defaultValue = "1")
    private Integer quantity = 1;
}
