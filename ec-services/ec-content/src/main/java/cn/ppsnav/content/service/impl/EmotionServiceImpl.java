package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.EmotionRecordMapper;
import cn.ppsnav.content.model.dto.EmotionRecordCreateDTO;
import cn.ppsnav.content.model.entity.EmotionRecord;
import cn.ppsnav.content.model.vo.Emotion17DaysVO;
import cn.ppsnav.content.model.vo.EmotionRecordVO;
import cn.ppsnav.content.service.EmotionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmotionServiceImpl implements EmotionService {

    private final EmotionRecordMapper emotionRecordMapper;

    @Override
    @Transactional
    public EmotionRecordVO createEmotionRecord(EmotionRecordCreateDTO dto) {
        validateCreate(dto);

        EmotionRecord exist = emotionRecordMapper.selectOne(new LambdaQueryWrapper<EmotionRecord>()
                .eq(EmotionRecord::getUserId, dto.getUserId())
                .eq(EmotionRecord::getRecordDate, dto.getRecordDate()));
        if (exist != null) {
            throw new IllegalStateException("当天情绪记录已存在，请使用修改逻辑");
        }

        EmotionRecord entity = new EmotionRecord();
        entity.setUserId(dto.getUserId());
        entity.setRecordDate(dto.getRecordDate());
        entity.setEmotionScore(dto.getEmotionScore());
        entity.setNote(dto.getNote());
        emotionRecordMapper.insert(entity);
        return EmotionRecordVO.from(entity);
    }

    @Override
    public Emotion17DaysVO getLast17Days(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(16);

        List<EmotionRecord> records = emotionRecordMapper.selectList(new LambdaQueryWrapper<EmotionRecord>()
                .eq(EmotionRecord::getUserId, userId)
                .between(EmotionRecord::getRecordDate, start, end)
                .orderByAsc(EmotionRecord::getRecordDate));

        List<Emotion17DaysVO.DayEmotionVO> days = records.stream().map(r -> Emotion17DaysVO.DayEmotionVO.builder()
                .recordDate(r.getRecordDate())
                .emotionScore(r.getEmotionScore())
                .emotionText(EmotionRecordVO.toText(r.getEmotionScore()))
                .build()).toList();

        double avg = records.isEmpty() ? 0D : records.stream().mapToInt(EmotionRecord::getEmotionScore).average().orElse(0D);

        return Emotion17DaysVO.builder()
                .userId(userId)
                .days(days)
                .averageScore(round2(avg))
                .averageText(toAverageText(avg))
                .build();
    }

    private void validateCreate(EmotionRecordCreateDTO dto) {
        if (dto.getUserId() == null || dto.getRecordDate() == null || dto.getEmotionScore() == null) {
            throw new IllegalArgumentException("userId/recordDate/emotionScore 不能为空");
        }
        if (dto.getEmotionScore() < 1 || dto.getEmotionScore() > 5) {
            throw new IllegalArgumentException("emotionScore 必须在 1~5 之间");
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private String toAverageText(double avg) {
        if (avg <= 1) return "很差";
        if (avg <= 2) return "低落";
        if (avg <= 3) return "平静";
        if (avg <= 4) return "愉悦";
        return "极佳";
    }
}
