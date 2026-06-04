package cn.ppsnav.payment.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AlipayRefundDTO {
    @NotBlank(message = "outTradeNo 不能为空")
    private String outTradeNo;

    @NotBlank(message = "refundRequestNo 不能为空")
    private String refundRequestNo;

    @NotNull(message = "refundAmountFen 不能为空")
    @Min(value = 1, message = "refundAmountFen 必须大于 0")
    private Long refundAmountFen;

    private String reason;
}
