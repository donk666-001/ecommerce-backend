package cn.ppsnav.content.service;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class WeeklySleepStatsResponse {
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
