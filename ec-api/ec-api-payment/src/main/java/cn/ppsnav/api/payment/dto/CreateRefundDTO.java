package cn.ppsnav.api.payment.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建退款流水请求（Feign 调用契约）。
 */
@Data
public class CreateRefundDTO {

    private Long paymentId;

    private Long orderId;

    private BigDecimal refundAmount;
}
