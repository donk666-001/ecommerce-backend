package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "经期月历查询请求")
public class MenstrualCalendarQueryDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "年份", example = "2026")
    private Integer year;
    @Schema(description = "月份", example = "5")
    private Integer month;
}
