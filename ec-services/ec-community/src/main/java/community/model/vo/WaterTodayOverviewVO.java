package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "今日饮水总览返回")
public class WaterTodayOverviewVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "统计日期", example = "2026-06-01")
    private LocalDate statDate;
    @Schema(description = "今日目标总毫升数", example = "2000")
    private Integer targetMl;
    @Schema(description = "一杯多少毫升", example = "250")
    private Integer cupMl;
    @Schema(description = "已喝总毫升数", example = "1500")
    private Integer currentMl;
    @Schema(description = "目标杯数", example = "8")
    private Integer targetCups;
    @Schema(description = "已喝杯数", example = "6")
    private Integer currentCups;
    @Schema(description = "还差多少毫升", example = "500")
    private Integer remainingMl;
    @Schema(description = "进度百分比", example = "75")
    private Integer progressPercent;
    @Schema(description = "页面提示文案")
    private String tipText;
}
