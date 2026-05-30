package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * 商品创建/更新 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "商品创建/更新请求")
public class ProductDTO {

    @NotBlank(message = "商品名称不能为空")
    @Schema(description = "商品名称", example = "枸杞红枣养生茶", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "商品图片（Base64编码）", example = "")
    private String image;

    @Schema(description = "商品标签（逗号分隔）", example = "滋阴,补气")
    private String tags;

    @NotNull(message = "原价不能为空")
    @DecimalMin(value = "0.01", message = "原价必须大于0")
    @Schema(description = "原价", example = "38.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal originalPrice;

    @NotNull(message = "折扣价不能为空")
    @DecimalMin(value = "0.01", message = "折扣价必须大于0")
    @Schema(description = "折扣价", example = "38.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal discountPrice;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负数")
    @Schema(description = "库存数量", example = "520", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer stock;

    @Schema(description = "配送说明", example = "全国包邮，48小时内发货")
    private String deliveryDescription;

    @Schema(description = "功效", example = "养肝明目、补气养血")
    private String efficacy;

    @Schema(description = "商品描述", example = "精选宁夏中宁枸杞与新疆若羌灰枣")
    private String description;

    @NotNull(message = "商品类别ID不能为空")
    @Schema(description = "商品类别ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long categoryId;

    @Schema(description = "状态：1=上架, 0=下架, 2=售罄", example = "1")
    private Integer status = 1;
}
