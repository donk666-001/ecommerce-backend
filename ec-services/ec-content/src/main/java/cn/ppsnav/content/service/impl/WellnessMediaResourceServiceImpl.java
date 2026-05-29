package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.WellnessMediaResourceMapper;
import cn.ppsnav.content.model.entity.WellnessMediaResource;
import cn.ppsnav.content.model.enums.WellnessMediaType;
import cn.ppsnav.content.model.vo.WellnessMediaResourceVO;
import cn.ppsnav.content.service.WellnessMediaResourceService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WellnessMediaResourceServiceImpl implements WellnessMediaResourceService {

    private final WellnessMediaResourceMapper wellnessMediaResourceMapper;

    @Override
    public List<WellnessMediaResourceVO> listSleepMusic() {
        return listByType(WellnessMediaType.SLEEP_MUSIC.getCode());
    }

    @Override
    public List<WellnessMediaResourceVO> listMeditationAudio() {
        return listByType(WellnessMediaType.MEDITATION_AUDIO.getCode());
    }

    private List<WellnessMediaResourceVO> listByType(String type) {
        return wellnessMediaResourceMapper.selectList(new LambdaQueryWrapper<WellnessMediaResource>()
                .eq(WellnessMediaResource::getMediaType, type)
                .eq(WellnessMediaResource::getStatus, 1))
                .stream().map(WellnessMediaResourceVO::from).toList();
    }
}
