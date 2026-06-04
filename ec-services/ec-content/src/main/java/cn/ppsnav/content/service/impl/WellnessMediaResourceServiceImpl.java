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
        LambdaQueryWrapper<WellnessMediaResource> strictQuery = new LambdaQueryWrapper<WellnessMediaResource>()
                .eq(WellnessMediaResource::getMediaType, type)
                .eq(WellnessMediaResource::getStatus, 1)
                .isNull(WellnessMediaResource::getDeletedAt)
                .orderByDesc(WellnessMediaResource::getCreatedAt);

        List<WellnessMediaResource> list = wellnessMediaResourceMapper.selectList(strictQuery);
        if (!list.isEmpty()) {
            return list.stream().map(WellnessMediaResourceVO::from).toList();
        }

        LambdaQueryWrapper<WellnessMediaResource> fallbackQuery = new LambdaQueryWrapper<WellnessMediaResource>()
                .eq(WellnessMediaResource::getStatus, 1)
                .isNull(WellnessMediaResource::getDeletedAt)
                .and(wrapper -> {
                    if (WellnessMediaType.SLEEP_MUSIC.getCode().equals(type)) {
                        wrapper.like(WellnessMediaResource::getMediaName, "睡")
                                .or()
                                .like(WellnessMediaResource::getMediaCategory, "助眠")
                                .or()
                                .like(WellnessMediaResource::getMediaCategory, "sleep")
                                .or()
                                .like(WellnessMediaResource::getMediaUrl, "mp3");
                    } else if (WellnessMediaType.MEDITATION_AUDIO.getCode().equals(type)) {
                        wrapper.like(WellnessMediaResource::getMediaName, "冥想")
                                .or()
                                .like(WellnessMediaResource::getMediaCategory, "冥想")
                                .or()
                                .like(WellnessMediaResource::getMediaCategory, "meditation")
                                .or()
                                .like(WellnessMediaResource::getDescription, "放松");
                    } else {
                        wrapper.eq(WellnessMediaResource::getMediaType, type);
                    }
                })
                .orderByDesc(WellnessMediaResource::getCreatedAt);

        return wellnessMediaResourceMapper.selectList(fallbackQuery)
                .stream()
                .map(WellnessMediaResourceVO::from)
                .toList();
    }
}
