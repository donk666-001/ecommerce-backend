package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "经期日详情查询请求")
public class MenstrualDayDetailQueryDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "查询日期", example = "2026-05-28")
    private LocalDate date;
}
