package cn.ppsnav.api.payment.client;

import cn.ppsnav.api.payment.dto.CreatePaymentDTO;
import cn.ppsnav.api.payment.dto.CreateRefundDTO;
import cn.ppsnav.api.payment.dto.PaymentDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 支付服务内部 Feign 客户端（供 ec-order 调用）。
 */
@FeignClient(name = "ec-payment", path = "/internal/payment")
public interface PaymentInternalClient {

    @PostMapping("/pay")
    Result<PaymentDTO> createPayment(@RequestBody CreatePaymentDTO dto);

    @PostMapping("/refund")
    Result<Void> createRefund(@RequestBody CreateRefundDTO dto);
}
