package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "今日饮食卡路里总览")
public class DietDailyCalorieSummaryVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "日期", example = "2026-06-01")
    private LocalDate date;
    @Schema(description = "今日总卡路里", example = "860")
    private Integer totalCalories;
    @Schema(description = "卡路里上限", example = "1800")
    private Integer calorieLimit;
    @Schema(description = "还差多少卡路里", example = "940")
    private Integer remainingCalories;
    @Schema(description = "是否超出上限")
    private Boolean overLimit;
    @Schema(description = "提示文案")
    private String tipText;
}
