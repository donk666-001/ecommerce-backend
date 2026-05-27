package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "周睡眠统计返回")
public class WeeklySleepStatsVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "本周开始日期", example = "2026-05-25")
    private LocalDate weekStart;
    @Schema(description = "本周结束日期", example = "2026-05-31")
    private LocalDate weekEnd;
    @Schema(description = "本周睡眠记录列表")
    private List<DailySleepVO> currentWeekRecords;
    @Schema(description = "本周平均睡眠分钟数", example = "44")
    private Integer currentWeekAverageSleepMinutes;
    @Schema(description = "上周平均睡眠分钟数", example = "38")
    private Integer lastWeekAverageSleepMinutes;
    @Schema(description = "与上周平均差值", example = "6")
    private Integer avgDiffFromLastWeek;

    @Data
    @Builder
    public static class DailySleepVO {
        @Schema(description = "记录日期", example = "2026-05-27")
        private LocalDate recordDate;
        @Schema(description = "睡眠分钟数", example = "54")
        private Integer sleepMinutes;
    }
}
