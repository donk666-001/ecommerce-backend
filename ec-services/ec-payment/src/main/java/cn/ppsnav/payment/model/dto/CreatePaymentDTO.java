package cn.ppsnav.payment.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建支付流水请求。
 */
@Data
@Schema(description = "创建支付流水请求")
public class CreatePaymentDTO {

    @NotNull
    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @NotNull
    @Schema(description = "订单号", example = "ORD20260101120000001")
    private String orderNo;

    @NotNull
    @Schema(description = "支付金额", example = "99.00")
    private BigDecimal amount;

    @NotNull
    @Schema(description = "支付方式：1=微信 2=支付宝", example = "1")
    private Integer paymentType;
}
