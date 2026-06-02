package cn.ppsnav.ai.mapper;

import cn.ppsnav.ai.model.entity.AiButlerUserMemory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 管家用户长期记忆 Mapper（L3）
 * 首期只读，不开放自动写入
 */
@Mapper
public interface AiButlerUserMemoryMapper extends BaseMapper<AiButlerUserMemory> {
}
