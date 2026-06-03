package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "今日饮水目标修改请求")
public class WaterTodayTargetUpdateDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "统计日期，不传默认今天", example = "2026-06-01")
    private LocalDate statDate;

    @Schema(description = "今日目标总毫升数", example = "2000")
    private Integer targetMl;

    @Schema(description = "一杯多少毫升", example = "250")
    private Integer cupMl;
}
