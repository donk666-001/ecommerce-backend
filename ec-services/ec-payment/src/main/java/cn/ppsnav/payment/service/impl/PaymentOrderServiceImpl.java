package cn.ppsnav.payment.service.impl;

import cn.ppsnav.payment.mapper.PaymentOrderMapper;
import cn.ppsnav.payment.model.dto.PaymentOrderCreateDTO;
import cn.ppsnav.payment.model.entity.PaymentOrder;
import cn.ppsnav.payment.model.enums.PaymentStatus;
import cn.ppsnav.payment.model.vo.PaymentOrderVO;
import cn.ppsnav.payment.service.PaymentOrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PaymentOrderServiceImpl implements PaymentOrderService {

    private final PaymentOrderMapper paymentOrderMapper;

    @Override
    @Transactional
    public PaymentOrderVO create(PaymentOrderCreateDTO dto) {
        PaymentOrder order = paymentOrderMapper.selectOne(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getOutTradeNo, dto.getOutTradeNo())
                .last("LIMIT 1"));

        if (order == null) {
            order = new PaymentOrder();
            order.setBusinessOrderNo(dto.getBusinessOrderNo());
            order.setOutTradeNo(dto.getOutTradeNo());
            order.setSubject(dto.getSubject());
            order.setTotalAmountFen(dto.getTotalAmountFen());
            order.setBody(dto.getBody());
            order.setPayStatus(PaymentStatus.PENDING.getCode());
            order.setPayMethod("ALIPAY");
            paymentOrderMapper.insert(order);
        } else {
            order.setBusinessOrderNo(dto.getBusinessOrderNo());
            order.setSubject(dto.getSubject());
            order.setTotalAmountFen(dto.getTotalAmountFen());
            order.setBody(dto.getBody());
            paymentOrderMapper.updateById(order);
        }
        return toVO(order);
    }

    @Override
    public PaymentOrder findByOutTradeNo(String outTradeNo) {
        PaymentOrder order = paymentOrderMapper.selectOne(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new IllegalArgumentException("支付订单不存在");
        }
        return order;
    }

    @Override
    @Transactional
    public PaymentOrderVO markPaid(String outTradeNo, String alipayTradeNo, String notifyPayload) {
        PaymentOrder order = paymentOrderMapper.selectOne(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new IllegalArgumentException("支付订单不存在");
        }
        if (PaymentStatus.PAID.getCode().equals(order.getPayStatus())) {
            return toVO(order);
        }
        order.setAlipayTradeNo(alipayTradeNo);
        order.setPayStatus(PaymentStatus.PAID.getCode());
        order.setPayTime(LocalDateTime.now());
        order.setNotifyPayload(StringUtils.hasText(notifyPayload) ? notifyPayload : order.getNotifyPayload());
        paymentOrderMapper.updateById(order);
        return toVO(order);
    }

    @Override
    @Transactional
    public PaymentOrderVO markRefunded(String outTradeNo) {
        PaymentOrder order = paymentOrderMapper.selectOne(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new IllegalArgumentException("支付订单不存在");
        }
        order.setPayStatus(PaymentStatus.REFUNDED.getCode());
        order.setRefundTime(LocalDateTime.now());
        paymentOrderMapper.updateById(order);
        return toVO(order);
    }

    @Override
    public boolean isPaid(String outTradeNo) {
        PaymentOrder order = paymentOrderMapper.selectOne(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .last("LIMIT 1"));
        return order != null && PaymentStatus.PAID.getCode().equals(order.getPayStatus());
    }

    private PaymentOrderVO toVO(PaymentOrder order) {
        return PaymentOrderVO.builder()
                .id(order.getId())
                .businessOrderNo(order.getBusinessOrderNo())
                .outTradeNo(order.getOutTradeNo())
                .alipayTradeNo(order.getAlipayTradeNo())
                .totalAmountFen(order.getTotalAmountFen())
                .subject(order.getSubject())
                .body(order.getBody())
                .payStatus(order.getPayStatus())
                .payStatusText(statusText(order.getPayStatus()))
                .payMethod(order.getPayMethod())
                .payTime(order.getPayTime())
                .refundTime(order.getRefundTime())
                .build();
    }

    private String statusText(Integer code) {
        if (code == null) return PaymentStatus.PENDING.getDesc();
        for (PaymentStatus status : PaymentStatus.values()) {
            if (status.getCode().equals(code)) return status.getDesc();
        }
        return "未知";
    }
}
