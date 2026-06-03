package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "近7日睡眠趋势")
public class WeeklySleepTrendVO {
    @Schema(description = "本周开始日期")
    private LocalDate weekStart;
    @Schema(description = "本周结束日期")
    private LocalDate weekEnd;
    @Schema(description = "本周每日睡眠记录")
    private List<DailySleepVO> currentWeekRecords;
    @Schema(description = "上周每日睡眠记录")
    private List<DailySleepVO> lastWeekRecords;
    @Schema(description = "本周平均睡眠时长（分钟）")
    private Integer currentWeekAverageSleepMinutes;
    @Schema(description = "上周平均睡眠时长（分钟）")
    private Integer lastWeekAverageSleepMinutes;
    @Schema(description = "与上周平均值差异（分钟）")
    private Integer avgDiffFromLastWeek;
    @Schema(description = "本周总睡眠时长（分钟）")
    private Integer currentWeekTotalSleepMinutes;
    @Schema(description = "上周总睡眠时长（分钟）")
    private Integer lastWeekTotalSleepMinutes;

    @Data
    @Builder
    public static class DailySleepVO {
        private LocalDate recordDate;
        private Integer sleepMinutes;
    }
}
