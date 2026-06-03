package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "每日卡路里上限设置请求")
public class DietDailyCalorieLimitSaveDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "设置日期，不传默认今天", example = "2026-06-01")
    private LocalDate limitDate;

    @Schema(description = "卡路里上限", example = "1800")
    private Integer calorieLimit;
}
