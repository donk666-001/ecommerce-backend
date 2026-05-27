package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class WeeklySleepStatsVO {
    Long userId;
    LocalDate weekStart;
    LocalDate weekEnd;
    List<DailySleepVO> currentWeekRecords;
    Integer currentWeekAverageSleepMinutes;
    Integer lastWeekAverageSleepMinutes;
    Integer avgDiffFromLastWeek;

    @Value
    @Builder
    public static class DailySleepVO {
        LocalDate recordDate;
        Integer sleepMinutes;
    }
}
