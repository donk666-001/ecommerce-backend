package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.MeditationContentMapper;
import cn.ppsnav.content.model.entity.MeditationContent;
import cn.ppsnav.content.model.enums.MeditationContentCategory;
import cn.ppsnav.content.model.vo.MeditationContentVO;
import cn.ppsnav.content.service.MeditationContentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MeditationContentServiceImpl implements MeditationContentService {

    private final MeditationContentMapper meditationContentMapper;

    @Override
    public List<MeditationContentVO> listForEmotion(Long userId) {
        return meditationContentMapper.selectList(new LambdaQueryWrapper<MeditationContent>()
                        .eq(MeditationContent::getStatus, 1)
                        .orderByDesc(MeditationContent::getCreatedAt)
                        .last("LIMIT 20"))
                .stream()
                .map(MeditationContentVO::from)
                .toList();
    }
}
