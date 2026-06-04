package cn.ppsnav.payment.service;

import cn.ppsnav.payment.mapper.PaymentMapper;
import cn.ppsnav.payment.mapper.PaymentRefundMapper;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.entity.Payment;
import cn.ppsnav.payment.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentRefundMapper paymentRefundMapper;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "baseMapper", paymentMapper);
    }

    @Test
    void createPayment_正常创建_返回支付流水() {
        when(paymentMapper.insert(any(Payment.class))).thenReturn(1);

        CreatePaymentDTO dto = new CreatePaymentDTO();
        dto.setOrderId(1L);
        dto.setOrderNo("ORD20260101120000001");
        dto.setAmount(new BigDecimal("99.00"));
        dto.setPaymentType(1);

        var result = paymentService.createPayment(dto);

        assertNotNull(result);
        assertNotNull(result.getTradeNo());
    }
}
