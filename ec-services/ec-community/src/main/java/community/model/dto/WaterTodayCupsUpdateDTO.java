package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "今日饮水杯数修改请求")
public class WaterTodayCupsUpdateDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "统计日期，不传默认今天", example = "2026-06-01")
    private LocalDate statDate;

    @Schema(description = "已喝杯数", example = "6")
    private Integer currentCups;
}
