package community.mapper;

import community.model.entity.CheckInMonthlyStat;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CheckInMilestoneProgressMapper extends BaseMapper<CheckInMonthlyStat> {
}
