package cn.ppsnav.payment.service.impl;

import cn.ppsnav.payment.mapper.PaymentMapper;
import cn.ppsnav.payment.mapper.PaymentRefundMapper;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import cn.ppsnav.payment.model.entity.PaymentRefund;
import cn.ppsnav.payment.service.PaymentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 支付流水服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl extends ServiceImpl<PaymentMapper, Payment> implements PaymentService {

    private final PaymentRefundMapper paymentRefundMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Payment createPayment(CreatePaymentDTO dto) {
        log.info("创建支付流水，订单号：{}", dto.getOrderNo());

        Payment payment = new Payment()
                .setOrderId(dto.getOrderId())
                .setOrderNo(dto.getOrderNo())
                .setAmount(dto.getAmount())
                .setPaymentType(dto.getPaymentType())
                .setStatus(1)
                .setTradeNo(generateTradeNo());

        save(payment);
        log.info("支付流水创建成功，流水号：{}", payment.getTradeNo());
        return payment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRefund(CreateRefundDTO dto) {
        log.info("创建退款流水，订单ID：{}", dto.getOrderId());

        PaymentRefund refund = new PaymentRefund()
                .setPaymentId(dto.getPaymentId())
                .setOrderId(dto.getOrderId())
                .setRefundAmount(dto.getRefundAmount())
                .setStatus(1)
                .setRefundNo(generateRefundNo());

        paymentRefundMapper.insert(refund);
        log.info("退款流水创建成功，退款单号：{}", refund.getRefundNo());
    }

    private String generateTradeNo() {
        return "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + (int) (Math.random() * 9000 + 1000);
    }

    private String generateRefundNo() {
        return "RFD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + (int) (Math.random() * 9000 + 1000);
    }
}
