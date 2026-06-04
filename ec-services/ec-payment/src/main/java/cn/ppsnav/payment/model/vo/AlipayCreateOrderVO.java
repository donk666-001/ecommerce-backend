package cn.ppsnav.payment.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AlipayCreateOrderVO {
    private String outTradeNo;
    private String orderStr;
    private String payUrl;
    private String qrCode;
}
