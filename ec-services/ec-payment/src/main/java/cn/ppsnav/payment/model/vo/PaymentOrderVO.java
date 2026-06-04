package cn.ppsnav.payment.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PaymentOrderVO {
    private Long id;
    private String businessOrderNo;
    private String outTradeNo;
    private String alipayTradeNo;
    private Long totalAmountFen;
    private String subject;
    private String body;
    private Integer payStatus;
    private String payStatusText;
    private String payMethod;
    private LocalDateTime payTime;
    private LocalDateTime refundTime;
}
