package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "周睡眠趋势返回")
public class WeeklySleepStatsVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "本周开始日期", example = "2026-05-25")
    private LocalDate weekStart;
    @Schema(description = "本周结束日期", example = "2026-05-31")
    private LocalDate weekEnd;
    @Schema(description = "本周每日睡眠总时长曲线")
    private List<DailySleepVO> currentWeekRecords;
    @Schema(description = "上周每日睡眠总时长曲线")
    private List<DailySleepVO> lastWeekRecords;
    @Schema(description = "本周平均睡眠时长（分钟）", example = "428")
    private Integer currentWeekAverageSleepMinutes;
    @Schema(description = "上周平均睡眠时长（分钟）", example = "416")
    private Integer lastWeekAverageSleepMinutes;
    @Schema(description = "本周比上周平均值变化（分钟）", example = "12")
    private Integer avgDiffFromLastWeek;
    @Schema(description = "本周总睡眠时长（分钟）", example = "2996")
    private Integer currentWeekTotalSleepMinutes;
    @Schema(description = "上周总睡眠时长（分钟）", example = "2912")
    private Integer lastWeekTotalSleepMinutes;

    @Data
    @Builder
    public static class DailySleepVO {
        @Schema(description = "记录日期", example = "2026-05-27")
        private LocalDate recordDate;
        @Schema(description = "当天睡眠总分钟数", example = "486")
        private Integer sleepMinutes;
    }
}
