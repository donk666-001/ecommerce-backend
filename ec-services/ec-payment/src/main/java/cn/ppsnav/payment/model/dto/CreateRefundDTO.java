package cn.ppsnav.payment.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建退款流水请求。
 */
@Data
@Schema(description = "创建退款流水请求")
public class CreateRefundDTO {

    @NotNull
    @Schema(description = "支付流水ID", example = "1")
    private Long paymentId;

    @NotNull
    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @NotNull
    @Schema(description = "退款金额", example = "99.00")
    private BigDecimal refundAmount;
}
