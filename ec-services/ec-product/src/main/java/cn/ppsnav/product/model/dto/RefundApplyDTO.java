package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * 退款申请 DTO（用户使用）
 */
@Data
@Accessors(chain = true)
@Schema(description = "退款申请请求")
public class RefundApplyDTO {

    @NotNull(message = "退款类型不能为空")
    @Schema(description = "退款类型：1=仅退款, 2=退货退款", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer refundType;

    @NotNull(message = "退款金额不能为空")
    @Schema(description = "退款金额", example = "198.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal refundAmount;

    @NotBlank(message = "退款原因不能为空")
    @Schema(description = "退款原因", example = "商品质量问题", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;

    @Schema(description = "退款说明/凭证描述", example = "收到商品有破损")
    private String description;
}
