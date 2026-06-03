package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "今日打卡心情返回")
public class CheckInMoodVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "打卡日期", example = "2026-06-01")
    private LocalDate checkinDate;

    @Schema(description = "心情，1=愉悦 2=平静 3=一般 4=疲惫 5=低落", example = "1")
    private Integer mood;

    @Schema(description = "心情文字", example = "愉悦")
    private String moodText;
}
