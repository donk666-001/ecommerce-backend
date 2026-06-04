package cn.ppsnav.payment.service;

import cn.ppsnav.payment.model.dto.AlipayCreateOrderDTO;
import cn.ppsnav.payment.model.dto.AlipayRefundDTO;
import cn.ppsnav.payment.model.vo.AlipayCreateOrderVO;
import cn.ppsnav.payment.model.vo.AlipayRefundVO;

public interface AlipayService {
    AlipayCreateOrderVO createOrder(AlipayCreateOrderDTO dto);

    String notifyPayResult(java.util.Map<String, String[]> params);

    AlipayRefundVO refund(AlipayRefundDTO dto);
}
