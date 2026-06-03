package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "饮食作息趋势概览")
public class DietSleepTrendVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "开始日期", example = "2026-05-25")
    private LocalDate startDate;

    @Schema(description = "结束日期", example = "2026-05-31")
    private LocalDate endDate;

    @Schema(description = "查询日期", example = "2026-06-01")
    private LocalDate queryDate;

    @Schema(description = "昨晚睡眠摘要")
    private community.model.vo.LastNightSleepVO lastNightSleep;

    @Schema(description = "近7日睡眠趋势")
    private WeeklySleepTrendVO weeklySleepTrend;

    @Schema(description = "近7日睡眠明细")
    private List<DaySleepVO> days;

    @Schema(description = "今日饮食建议")
    private String dietAdvice;

    @Schema(description = "作息建议")
    private String routineAdvice;

    @Schema(description = "今日饮食卡片文案")
    private String todayDietCardText;

    @Schema(description = "饮食记录列表")
    private List<DietRecordVO> dietRecords;

    @Schema(description = "本周平均睡眠分钟数")
    private Double avgMinutes;

    @Schema(description = "建议标题")
    private String adviceTitle;

    @Schema(description = "建议说明")
    private String adviceDesc;

    @Data
    @Builder
    public static class DaySleepVO {
        private LocalDate date;
        private Integer totalMinutes;
        private Integer segmentCount;
        private Integer avgQuality;
    }
}
