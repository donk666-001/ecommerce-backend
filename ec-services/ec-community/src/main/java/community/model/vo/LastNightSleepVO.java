package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "昨晚睡眠摘要")
public class LastNightSleepVO {
    private LocalDate sleepDate;
    private Integer totalSleepMinutes;
    private Integer avgSleepMinutes;
    private Integer sleepQuality;
    private String sleepQualityText;
    private String sleepStageText;
    private String sleepSummary;
}
