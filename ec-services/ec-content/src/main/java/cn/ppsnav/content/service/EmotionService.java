package cn.ppsnav.content.service;

import cn.ppsnav.content.model.dto.EmotionRecordCreateDTO;
import cn.ppsnav.content.model.vo.Emotion17DaysVO;
import cn.ppsnav.content.model.vo.EmotionRecordVO;

public interface EmotionService {
    EmotionRecordVO createEmotionRecord(EmotionRecordCreateDTO dto);

    Emotion17DaysVO getLast17Days(Long userId);
}
