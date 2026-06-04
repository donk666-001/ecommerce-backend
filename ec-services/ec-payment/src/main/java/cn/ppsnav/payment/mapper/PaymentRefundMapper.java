package cn.ppsnav.payment.mapper;

import cn.ppsnav.payment.model.entity.PaymentRefund;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退款流水 Mapper。
 */
@Mapper
public interface PaymentRefundMapper extends BaseMapper<PaymentRefund> {
}
