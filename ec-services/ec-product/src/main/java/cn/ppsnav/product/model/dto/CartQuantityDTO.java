package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 购物车数量更新 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "购物车数量更新请求")
public class CartQuantityDTO {

    @NotNull(message = "数量不能为空")
    @Schema(description = "新数量", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer quantity;
}
