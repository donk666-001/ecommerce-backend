package cn.ppsnav.content.service;

import cn.ppsnav.content.model.vo.MeditationContentVO;

import java.util.List;

public interface MeditationContentService {
    List<MeditationContentVO> listForEmotion(Long userId);
}
