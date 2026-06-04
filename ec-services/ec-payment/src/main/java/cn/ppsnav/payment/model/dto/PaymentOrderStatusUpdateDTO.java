package cn.ppsnav.payment.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PaymentOrderStatusUpdateDTO {
    private String outTradeNo;
    private String tradeNo;
    private Integer payStatus;
    private LocalDateTime paidAt;
    private String rawNotifyData;
}
