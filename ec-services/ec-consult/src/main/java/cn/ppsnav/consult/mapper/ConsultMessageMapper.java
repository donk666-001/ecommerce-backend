package cn.ppsnav.consult.mapper;

import cn.ppsnav.consult.model.entity.ConsultMessage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 咨询消息 Mapper
 */
@Mapper
public interface ConsultMessageMapper extends BaseMapper<ConsultMessage> {
}
