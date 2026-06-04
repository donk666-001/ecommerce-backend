package cn.ppsnav.payment.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AlipayCreateOrderDTO {

    @NotBlank(message = "businessOrderNo 不能为空")
    private String businessOrderNo;

    @NotBlank(message = "outTradeNo 不能为空")
    private String outTradeNo;

    @NotBlank(message = "subject 不能为空")
    private String subject;

    @NotNull(message = "totalAmountFen 不能为空")
    @Min(value = 1, message = "totalAmountFen 必须大于 0")
    private Long totalAmountFen;

    /**
     * 可选：商品描述
     */
    private String body;

    /**
     * 是否二维码支付，true=返回 qrCode，false=返回网页支付表单
     */
    private Boolean qrPay = Boolean.TRUE;
}
