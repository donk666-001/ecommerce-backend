package cn.ppsnav.payment.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AlipayRefundVO {
    private String outTradeNo;
    private String refundRequestNo;
    private Long refundAmountFen;
    private Boolean success;
    private String rawResult;
}
