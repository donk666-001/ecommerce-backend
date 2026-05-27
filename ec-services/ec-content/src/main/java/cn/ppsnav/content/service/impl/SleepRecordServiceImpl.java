package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.model.dto.AppleWatchSleepImportDTO;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.vo.AppleWatchSleepImportVO;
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
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SleepRecordServiceImpl implements SleepRecordService {

    private static final ZoneId CN_ZONE = ZoneId.of("Asia/Shanghai");

    private final SleepRecordMapper sleepRecordMapper;

    @Override
    @Transactional
    public SleepRecordVO createSleepRecord(SleepRecordCreateDTO dto) {
        validateCreate(dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality(), dto.getSleepStage());
        LocalDate recordDate = dto.getSleepTime().atZoneSameInstant(CN_ZONE).toLocalDate();

        SleepRecord entity = buildEntity(new SleepRecord(), dto.getUserId(), recordDate, dto.getSleepTime(), dto.getWakeTime(),
                dto.getSleepQuality(), dto.getSleepStage(), dto.getSleepTagsJson());
        sleepRecordMapper.insert(entity);
        return SleepRecordVO.from(entity);
    }

    @Override
    @Transactional
    public SleepRecordVO updateSleepRecord(SleepRecordUpdateDTO dto) {
        if (dto.getId() == null) {
            throw new IllegalArgumentException("更新时 id 不能为空");
        }
        validateCreate(dto.getUserId(), dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality(), dto.getSleepStage());

        SleepRecord entity = sleepRecordMapper.selectById(dto.getId());
        if (entity == null) {
            throw new IllegalArgumentException("睡眠记录不存在，id=" + dto.getId());
        }

        LocalDate recordDate = dto.getSleepTime().atZoneSameInstant(CN_ZONE).toLocalDate();
        buildEntity(entity, dto.getUserId(), recordDate, dto.getSleepTime(), dto.getWakeTime(), dto.getSleepQuality(), dto.getSleepStage(), dto.getSleepTagsJson());
        sleepRecordMapper.updateById(entity);
        return SleepRecordVO.from(entity);
    }

    @Override
    public List<SleepRecordVO> getSleepRecordsByDate(Long userId, LocalDate date) {
        if (userId == null || date == null) {
            throw new IllegalArgumentException("userId/date 不能为空");
        }
        List<SleepRecord> entities = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .eq(SleepRecord::getRecordDate, date)
                .orderByAsc(SleepRecord::getSleepTime));
        return entities.stream().map(SleepRecordVO::from).toList();
    }

    @Override
    public WeeklySleepStatsVO getWeeklyStats(Long userId) {
        LocalDate today = LocalDate.now(CN_ZONE);
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        LocalDate lastWeekStart = weekStart.minusWeeks(1);
        LocalDate lastWeekEnd = weekEnd.minusWeeks(1);

        List<SleepRecord> currentWeekRecords = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .between(SleepRecord::getRecordDate, weekStart, weekEnd)
                .orderByAsc(SleepRecord::getSleepTime));
        List<SleepRecord> lastWeekRecords = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .between(SleepRecord::getRecordDate, lastWeekStart, lastWeekEnd)
                .orderByAsc(SleepRecord::getSleepTime));

        int currentAvg = avgMinutes(currentWeekRecords);
        int lastAvg = avgMinutes(lastWeekRecords);

        return WeeklySleepStatsVO.builder()
                .userId(userId)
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

    @Override
    @Transactional
    public AppleWatchSleepImportVO importAppleWatchSleep(AppleWatchSleepImportDTO dto) {
        if (dto.getUserId() == null || dto.getSleepData() == null || dto.getSleepData().isEmpty()) {
            throw new IllegalArgumentException("userId/sleepData 不能为空");
        }
        long importedCount = 0;
        for (AppleWatchSleepImportDTO.SleepSegmentDTO segment : dto.getSleepData()) {
            validateImportSegment(segment);
            LocalDate recordDate = segment.getStartTime().atZoneSameInstant(CN_ZONE).toLocalDate();
            SleepRecord entity = new SleepRecord();
            buildEntity(entity, dto.getUserId(), recordDate, segment.getStartTime(), segment.getEndTime(), 5, segment.getType(), null);
            sleepRecordMapper.insert(entity);
            importedCount++;
        }
        return AppleWatchSleepImportVO.builder().importedCount(importedCount).userId(dto.getUserId()).build();
    }

    private int avgMinutes(List<SleepRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        return (int) Math.round(records.stream().mapToInt(SleepRecord::getSleepMinutes).average().orElse(0));
    }

    private SleepRecord buildEntity(SleepRecord entity, Long userId, LocalDate recordDate, OffsetDateTime sleepTime, OffsetDateTime wakeTime,
                                    Integer sleepQuality, String sleepStage, String sleepTagsJson) {
        int sleepMinutes = (int) Duration.between(sleepTime, wakeTime).toMinutes();
        if (sleepMinutes <= 0) {
            throw new IllegalArgumentException("wakeTime 必须晚于 sleepTime");
        }
        entity.setUserId(userId);
        entity.setRecordDate(recordDate);
        entity.setSleepTime(sleepTime.toLocalDateTime());
        entity.setWakeTime(wakeTime.toLocalDateTime());
        entity.setSleepMinutes(sleepMinutes);
        entity.setSleepQuality(sleepQuality);
        entity.setSleepStage(normalizeStage(sleepStage));
        entity.setSleepTagsJson(sleepTagsJson);
        return entity;
    }

    private String normalizeStage(String stage) {
        if (stage == null) {
            throw new IllegalArgumentException("sleepStage 不能为空");
        }
        return switch (stage.toLowerCase()) {
            case "awake" -> "awake";
            case "light", "core" -> "core";
            case "deep" -> "deep";
            case "rem" -> "rem";
            default -> throw new IllegalArgumentException("不支持的睡眠阶段：" + stage);
        };
    }

    private void validateCreate(Long userId, OffsetDateTime sleepTime, OffsetDateTime wakeTime, Integer sleepQuality, String sleepStage) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (sleepTime == null || wakeTime == null) {
            throw new IllegalArgumentException("sleepTime/wakeTime 不能为空");
        }
        if (sleepQuality == null || sleepQuality < 1 || sleepQuality > 5) {
            throw new IllegalArgumentException("sleepQuality 必须在 1~5 之间");
        }
        normalizeStage(sleepStage);
    }

    private void validateImportSegment(AppleWatchSleepImportDTO.SleepSegmentDTO segment) {
        if (segment.getStartTime() == null || segment.getEndTime() == null || segment.getType() == null) {
            throw new IllegalArgumentException("sleepData 中 startTime/endTime/type 不能为空");
        }
        normalizeStage(segment.getType());
    }
}
