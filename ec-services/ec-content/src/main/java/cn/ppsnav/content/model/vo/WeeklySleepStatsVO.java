package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class WeeklySleepStatsVO {
    private Long userId;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private List<DailySleepVO> currentWeekRecords;
    private Integer currentWeekAverageSleepMinutes;
    private Integer lastWeekAverageSleepMinutes;
    private Integer avgDiffFromLastWeek;

    @Data
    @Builder
    public static class DailySleepVO {
        private LocalDate recordDate;
        private Integer sleepMinutes;
    }
}
