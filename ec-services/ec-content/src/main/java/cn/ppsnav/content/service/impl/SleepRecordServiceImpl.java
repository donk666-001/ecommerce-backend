package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.model.dto.AppleWatchSleepImportDTO;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.enums.SleepQualityType;
import cn.ppsnav.content.model.enums.SleepStageType;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

        List<SleepRecord> currentWeekRecordsRaw = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .between(SleepRecord::getRecordDate, weekStart, weekEnd)
                .orderByAsc(SleepRecord::getRecordDate)
                .orderByAsc(SleepRecord::getSleepTime));
        List<SleepRecord> lastWeekRecordsRaw = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .between(SleepRecord::getRecordDate, lastWeekStart, lastWeekEnd)
                .orderByAsc(SleepRecord::getRecordDate)
                .orderByAsc(SleepRecord::getSleepTime));

        List<WeeklySleepStatsVO.DailySleepVO> currentWeekRecords = buildDailyCurve(weekStart, weekEnd, currentWeekRecordsRaw);
        List<WeeklySleepStatsVO.DailySleepVO> lastWeekRecords = buildDailyCurve(lastWeekStart, lastWeekEnd, lastWeekRecordsRaw);

        int currentTotal = currentWeekRecords.stream().mapToInt(v -> v.getSleepMinutes() == null ? 0 : v.getSleepMinutes()).sum();
        int lastTotal = lastWeekRecords.stream().mapToInt(v -> v.getSleepMinutes() == null ? 0 : v.getSleepMinutes()).sum();
        int currentAvg = currentWeekRecords.isEmpty() ? 0 : (int) Math.round((double) currentTotal / currentWeekRecords.size());
        int lastAvg = lastWeekRecords.isEmpty() ? 0 : (int) Math.round((double) lastTotal / lastWeekRecords.size());

        return WeeklySleepStatsVO.builder()
                .userId(userId)
                .weekStart(weekStart)
                .weekEnd(weekEnd)
                .currentWeekRecords(currentWeekRecords)
                .lastWeekRecords(lastWeekRecords)
                .currentWeekAverageSleepMinutes(currentAvg)
                .lastWeekAverageSleepMinutes(lastAvg)
                .avgDiffFromLastWeek(currentAvg - lastAvg)
                .currentWeekTotalSleepMinutes(currentTotal)
                .lastWeekTotalSleepMinutes(lastTotal)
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

    private List<WeeklySleepStatsVO.DailySleepVO> buildDailyCurve(LocalDate start, LocalDate end, List<SleepRecord> raw) {
        Map<LocalDate, Integer> totalByDate = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            totalByDate.put(d, 0);
        }
        for (SleepRecord r : raw) {
            totalByDate.merge(r.getRecordDate(), r.getSleepMinutes(), Integer::sum);
        }
        List<WeeklySleepStatsVO.DailySleepVO> list = new ArrayList<>();
        for (Map.Entry<LocalDate, Integer> entry : totalByDate.entrySet()) {
            list.add(WeeklySleepStatsVO.DailySleepVO.builder()
                    .recordDate(entry.getKey())
                    .sleepMinutes(entry.getValue())
                    .build());
        }
        return list;
    }

    private SleepRecord buildEntity(SleepRecord entity, Long userId, LocalDate recordDate, OffsetDateTime sleepTime, OffsetDateTime wakeTime,
                                    Integer sleepQuality, String sleepStage, String sleepTagsJson) {
        Duration sleepDuration = Duration.between(sleepTime, wakeTime);
        if (sleepDuration.isZero() || sleepDuration.isNegative()) {
            throw new IllegalArgumentException("wakeTime 必须晚于 sleepTime");
        }
        int sleepMinutes = toStoredMinutes(sleepDuration);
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

    private int toStoredMinutes(Duration sleepDuration) {
        long sleepSeconds = sleepDuration.getSeconds();
        if (sleepDuration.getNano() > 0) {
            sleepSeconds++;
        }
        long sleepMinutes = (sleepSeconds + 59) / 60;
        if (sleepMinutes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("sleep duration is too long");
        }
        return (int) sleepMinutes;
    }

    private String normalizeStage(String stage) {
        return SleepStageType.fromCode(stage).getCode();
    }

    private void validateCreate(Long userId, OffsetDateTime sleepTime, OffsetDateTime wakeTime, Integer sleepQuality, String sleepStage) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (sleepTime == null || wakeTime == null) {
            throw new IllegalArgumentException("sleepTime/wakeTime 不能为空");
        }
        SleepQualityType.fromCode(sleepQuality);
        SleepStageType.fromCode(sleepStage);
    }

    private void validateImportSegment(AppleWatchSleepImportDTO.SleepSegmentDTO segment) {
        if (segment.getStartTime() == null || segment.getEndTime() == null || segment.getType() == null) {
            throw new IllegalArgumentException("sleepData 中 startTime/endTime/type 不能为空");
        }
        SleepStageType.fromCode(segment.getType());
    }
}
