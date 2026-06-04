package cn.ppsnav.api.payment.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付流水结果（Feign 调用返回）。
 */
@Data
public class PaymentDTO {

    private Long id;

    private String tradeNo;

    private Integer status;

    private BigDecimal amount;
}
