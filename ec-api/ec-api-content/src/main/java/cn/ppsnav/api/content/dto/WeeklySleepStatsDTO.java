package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class WeeklySleepStatsDTO {
    private Long userId;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private List<DailySleepDTO> currentWeekRecords;
    private List<DailySleepDTO> lastWeekRecords;
    private Integer currentWeekAverageSleepMinutes;
    private Integer lastWeekAverageSleepMinutes;
    private Integer avgDiffFromLastWeek;
    private Integer currentWeekTotalSleepMinutes;
    private Integer lastWeekTotalSleepMinutes;

    @Data
    public static class DailySleepDTO {
        private LocalDate recordDate;
        private Integer sleepMinutes;
    }
}
