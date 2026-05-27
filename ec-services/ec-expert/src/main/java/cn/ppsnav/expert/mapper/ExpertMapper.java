package cn.ppsnav.expert.mapper;

import cn.ppsnav.expert.model.entity.Expert;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 专家主表 Mapper
 */
@Mapper
public interface ExpertMapper extends BaseMapper<Expert> {
}
