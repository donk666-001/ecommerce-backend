package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "本周打卡查询请求")
public class CheckInWeekQueryDTO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "周内任意一天，不传默认今天", example = "2026-06-01")
    private LocalDate date;
}
