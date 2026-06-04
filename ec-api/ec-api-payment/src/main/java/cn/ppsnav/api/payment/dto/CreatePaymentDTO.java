package cn.ppsnav.api.payment.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建支付流水请求（Feign 调用契约）。
 */
@Data
public class CreatePaymentDTO {

    private Long orderId;

    private String orderNo;

    private BigDecimal amount;

    private Integer paymentType;
}
