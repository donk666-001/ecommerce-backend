package cn.ppsnav.content.service;

import cn.ppsnav.content.model.vo.WellnessMediaResourceVO;

import java.util.List;

public interface WellnessMediaResourceService {
    List<WellnessMediaResourceVO> listSleepMusic();

    List<WellnessMediaResourceVO> listMeditationAudio();
}
