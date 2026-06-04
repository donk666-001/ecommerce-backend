package cn.ppsnav.payment.service;

import cn.ppsnav.payment.model.dto.PaymentOrderCreateDTO;
import cn.ppsnav.payment.model.vo.PaymentOrderVO;

public interface PaymentOrderService {
    PaymentOrderVO create(PaymentOrderCreateDTO dto);

    PaymentOrderVO markPaid(String outTradeNo, String alipayTradeNo, String notifyPayload);

    PaymentOrderVO markRefunded(String outTradeNo);

    boolean isPaid(String outTradeNo);

    cn.ppsnav.payment.model.entity.PaymentOrder findByOutTradeNo(String outTradeNo);
}
