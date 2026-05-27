package cn.ppsnav.content.service;

import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.repository.SleepRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SleepRecordService {

    private final SleepRecordRepository sleepRecordRepository;

    @Transactional
    public SleepRecordResponse createSleepRecord(SleepRecordRequest req) {
        validateRequest(req);

        LocalDate recordDate = req.getWakeTime().toLocalDate();
        sleepRecordRepository.findByUserIdAndRecordDate(req.getUserId(), recordDate)
                .ifPresent(e -> {
                    throw new IllegalStateException("当天睡眠记录已存在，请使用更新接口");
                });

        SleepRecord entity = new SleepRecord();
        fillEntity(entity, req, recordDate);
        SleepRecord saved = sleepRecordRepository.save(entity);
        return SleepRecordResponse.from(saved);
    }

    @Transactional
    public SleepRecordResponse updateSleepRecord(SleepRecordRequest req) {
        validateRequest(req);
        if (req.getId() == null) {
            throw new IllegalArgumentException("更新时 id 不能为空");
        }

        Long id = req.getId();
        SleepRecord entity = sleepRecordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("睡眠记录不存在，id=" + id));

        LocalDate recordDate = req.getWakeTime().toLocalDate();
        sleepRecordRepository.findByUserIdAndRecordDate(req.getUserId(), recordDate)
                .filter(e -> !e.getId().equals(id))
                .ifPresent(e -> {
                    throw new IllegalStateException("该用户当天已存在其他睡眠记录");
                });

        fillEntity(entity, req, recordDate);
        SleepRecord saved = sleepRecordRepository.save(entity);
        return SleepRecordResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public SleepRecordResponse getTodaySleepRecord(Long userId) {
        SleepRecord entity = sleepRecordRepository.findByUserIdAndRecordDate(userId, LocalDate.now())
                .orElseThrow(() -> new IllegalArgumentException("今日暂无睡眠记录"));
        return SleepRecordResponse.from(entity);
    }

    @Transactional(readOnly = true)
    public WeeklySleepStatsResponse getWeeklyStats(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);

        LocalDate lastWeekStart = weekStart.minusWeeks(1);
        LocalDate lastWeekEnd = weekEnd.minusWeeks(1);

        List<SleepRecord> currentWeekRecords = sleepRecordRepository
                .findByUserIdAndRecordDateBetweenOrderByRecordDateAsc(userId, weekStart, weekEnd);
        List<SleepRecord> lastWeekRecords = sleepRecordRepository
                .findByUserIdAndRecordDateBetweenOrderByRecordDateAsc(userId, lastWeekStart, lastWeekEnd);

        int currentAvg = avgMinutes(currentWeekRecords);
        int lastAvg = avgMinutes(lastWeekRecords);

        return WeeklySleepStatsResponse.builder()
                .userId(userId)
                .weekStart(weekStart)
                .weekEnd(weekEnd)
                .currentWeekRecords(currentWeekRecords.stream()
                        .map(r -> WeeklySleepStatsResponse.DailySleepVO.builder()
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

    private void fillEntity(SleepRecord entity, SleepRecordRequest req, LocalDate recordDate) {
        int sleepMinutes = (int) Duration.between(req.getSleepTime(), req.getWakeTime()).toMinutes();
        if (sleepMinutes <= 0) {
            throw new IllegalArgumentException("wakeTime 必须晚于 sleepTime");
        }

        entity.setUserId(req.getUserId());
        entity.setRecordDate(recordDate);
        entity.setSleepTime(req.getSleepTime());
        entity.setWakeTime(req.getWakeTime());
        entity.setSleepMinutes(sleepMinutes);
        entity.setSleepQuality(req.getSleepQuality());
        entity.setSleepTagsJson(req.getSleepTagsJson());
    }

    private void validateRequest(SleepRecordRequest req) {
        if (req.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (req.getSleepTime() == null || req.getWakeTime() == null) {
            throw new IllegalArgumentException("sleepTime/wakeTime 不能为空");
        }
        if (req.getSleepQuality() == null || req.getSleepQuality() < 1 || req.getSleepQuality() > 5) {
            throw new IllegalArgumentException("sleepQuality 必须在 1~5 之间");
        }
    }
}
