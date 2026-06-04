package cn.ppsnav.payment.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import cn.ppsnav.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 支付内部接口（仅供服务间 Feign 调用）。
 */
@RestController
@RequestMapping("/internal/payment")
@RequiredArgsConstructor
@Tag(name = "支付内部接口", description = "服务间 Feign 调用专用，不对外暴露")
public class PaymentInternalController {

    private final PaymentService paymentService;

    @PostMapping("/pay")
    @Operation(summary = "创建支付流水", description = "支付时 ec-order 调用，参与 Seata 全局事务")
    public Result<Payment> createPayment(@Valid @RequestBody CreatePaymentDTO dto) {
        return Result.success(paymentService.createPayment(dto));
    }

    @PostMapping("/refund")
    @Operation(summary = "创建退款流水", description = "退款审核通过时 ec-order 调用，参与 Seata 全局事务")
    public Result<Void> createRefund(@Valid @RequestBody CreateRefundDTO dto) {
        paymentService.createRefund(dto);
        return Result.success();
    }
}
