package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "经期预测返回")
public class MenstrualPredictVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "最后一次月经开始日期", example = "2026-05-28")
    private LocalDate lastPeriodStartDate;
    @Schema(description = "预测下次月经开始日期", example = "2026-06-25")
    private LocalDate predictedNextPeriodStartDate;
    @Schema(description = "预测下次月经结束日期", example = "2026-06-29")
    private LocalDate predictedNextPeriodEndDate;
    @Schema(description = "平均周期天数", example = "28")
    private Integer averageCycleDays;
    @Schema(description = "平均经期天数", example = "5")
    private Integer averagePeriodDays;
    @Schema(description = "置信等级", example = "MEDIUM")
    private String confidenceLevel;
    @Schema(description = "置信分数", example = "0.76")
    private Double confidenceScore;
    @Schema(description = "历史周期列表")
    private List<CycleHistoryVO> historyCycles;

    @Data
    @Builder
    public static class CycleHistoryVO {
        @Schema(description = "周期开始日期", example = "2026-05-28")
        private LocalDate startDate;
        @Schema(description = "周期天数", example = "28")
        private Integer cycleDays;
    }
}
