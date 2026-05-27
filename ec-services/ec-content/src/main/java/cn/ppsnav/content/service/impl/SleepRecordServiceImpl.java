package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.dto.WeeklySleepStatsQueryDTO;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.vo.SleepRecordVO;
import cn.ppsnav.content.model.vo.WeeklySleepStatsVO;
import cn.ppsnav.content.service.SleepRecordService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SleepRecordServiceImpl implements SleepRecordService {

    private final SleepRecordMapper sleepRecordMapper;

    @Override
    @Transactional
    public SleepRecordVO createSleepRecord(SleepRecordCreateDTO dto) {
        validateCreate(dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality());

        LocalDate recordDate = dto.getWakeTime().toLocalDate();
        SleepRecord exists = sleepRecordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, dto.getUserId())
                .eq(SleepRecord::getRecordDate, recordDate));
        if (exists != null) {
            throw new IllegalStateException("当天睡眠记录已存在，请使用更新接口");
        }

        SleepRecord entity = buildEntity(new SleepRecord(), dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality(), dto.getSleepTagsJson(), recordDate);
        sleepRecordMapper.insert(entity);
        return SleepRecordVO.from(entity);
    }

    @Override
    @Transactional
    public SleepRecordVO updateSleepRecord(SleepRecordUpdateDTO dto) {
        if (dto.getId() == null) {
            throw new IllegalArgumentException("更新时 id 不能为空");
        }
        validateCreate(dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality());

        SleepRecord entity = sleepRecordMapper.selectById(dto.getId());
        if (entity == null) {
            throw new IllegalArgumentException("睡眠记录不存在，id=" + dto.getId());
        }

        LocalDate recordDate = dto.getWakeTime().toLocalDate();
        SleepRecord exists = sleepRecordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, dto.getUserId())
                .eq(SleepRecord::getRecordDate, recordDate)
                .ne(SleepRecord::getId, dto.getId()));
        if (exists != null) {
            throw new IllegalStateException("该用户当天已存在其他睡眠记录");
        }

        buildEntity(entity, dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality(), dto.getSleepTagsJson(), recordDate);
        sleepRecordMapper.updateById(entity);
        return SleepRecordVO.from(entity);
    }

    @Override
    public SleepRecordVO getTodaySleepRecord(WeeklySleepStatsQueryDTO dto) {
        SleepRecord entity = sleepRecordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, dto.getUserId())
                .eq(SleepRecord::getRecordDate, LocalDate.now()));
        if (entity == null) {
            throw new IllegalArgumentException("今日暂无睡眠记录");
        }
        return SleepRecordVO.from(entity);
    }

    @Override
    public WeeklySleepStatsVO getWeeklyStats(WeeklySleepStatsQueryDTO dto) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        LocalDate lastWeekStart = weekStart.minusWeeks(1);
        LocalDate lastWeekEnd = weekEnd.minusWeeks(1);

        List<SleepRecord> currentWeekRecords = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, dto.getUserId())
                .between(SleepRecord::getRecordDate, weekStart, weekEnd)
                .orderByAsc(SleepRecord::getRecordDate));
        List<SleepRecord> lastWeekRecords = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, dto.getUserId())
                .between(SleepRecord::getRecordDate, lastWeekStart, lastWeekEnd)
                .orderByAsc(SleepRecord::getRecordDate));

        int currentAvg = avgMinutes(currentWeekRecords);
        int lastAvg = avgMinutes(lastWeekRecords);

        return WeeklySleepStatsVO.builder()
                .userId(dto.getUserId())
                .weekStart(weekStart)
                .weekEnd(weekEnd)
                .currentWeekRecords(currentWeekRecords.stream()
                        .map(r -> WeeklySleepStatsVO.DailySleepVO.builder()
                                .recordDate(r.getRecordDate())
                                .sleepMinutes(r.getSleepMinutes())
                                .build())
                        .toList())
                .currentWeekAverageSleepMinutes(currentAvg)
                .lastWeekAverageSleepMinutes(lastAvg)
                .avgDiffFromLastWeek(currentAvg - lastAvg)
                .build();
    }

    private int avgMinutes(List<SleepRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        return (int) Math.round(records.stream().mapToInt(SleepRecord::getSleepMinutes).average().orElse(0));
    }

    private SleepRecord buildEntity(SleepRecord entity, Long userId, java.time.LocalDateTime sleepTime, java.time.LocalDateTime wakeTime,
                                    Integer sleepQuality, String sleepTagsJson, LocalDate recordDate) {
        int sleepMinutes = (int) Duration.between(sleepTime, wakeTime).toMinutes();
        if (sleepMinutes <= 0) {
            throw new IllegalArgumentException("wakeTime 必须晚于 sleepTime");
        }
        entity.setUserId(userId);
        entity.setRecordDate(recordDate);
        entity.setSleepTime(sleepTime);
        entity.setWakeTime(wakeTime);
        entity.setSleepMinutes(sleepMinutes);
        entity.setSleepQuality(sleepQuality);
        entity.setSleepTagsJson(sleepTagsJson);
        return entity;
    }

    private void validateCreate(Long userId, java.time.LocalDateTime sleepTime, java.time.LocalDateTime wakeTime, Integer sleepQuality) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (sleepTime == null || wakeTime == null) {
            throw new IllegalArgumentException("sleepTime/wakeTime 不能为空");
        }
        if (sleepQuality == null || sleepQuality < 1 || sleepQuality > 5) {
            throw new IllegalArgumentException("sleepQuality 必须在 1~5 之间");
        }
    }
}
