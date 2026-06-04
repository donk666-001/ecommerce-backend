package cn.ppsnav.payment.mapper;

import cn.ppsnav.payment.model.entity.Payment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付流水 Mapper。
 */
@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {
}
