package cn.ppsnav.payment.service;

import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 支付流水服务接口。
 */
public interface PaymentService extends IService<Payment> {

    /**
     * 创建支付流水。
     */
    Payment createPayment(CreatePaymentDTO dto);

    /**
     * 创建退款流水。
     */
    void createRefund(CreateRefundDTO dto);
}
