package cn.ppsnav.payment.client;

import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "ec-product")
public interface ProductOrderFeignClient {

    @PostMapping("/orders/internal/{orderNo}/paid")
    Result<Void> markOrderPaid(@PathVariable("orderNo") String orderNo,
                               @RequestParam(required = false) String alipayTradeNo,
                               @RequestParam(required = false, defaultValue = "2") Integer paymentType);
}
