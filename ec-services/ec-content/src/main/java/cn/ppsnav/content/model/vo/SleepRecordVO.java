package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.enums.SleepQualityType;
import cn.ppsnav.content.model.enums.SleepStageType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "睡眠记录返回")
public class SleepRecordVO {
    @Schema(description = "记录ID", example = "12")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-27")
    private LocalDate recordDate;
    @Schema(description = "睡眠开始时间", example = "2026-05-27T00:12:00")
    private LocalDateTime sleepTime;
    @Schema(description = "睡眠结束时间", example = "2026-05-27T01:06:00")
    private LocalDateTime wakeTime;
    @Schema(description = "睡眠分钟数", example = "54")
    private Integer sleepMinutes;
    @Schema(description = "睡眠质量，1~5", example = "5")
    private Integer sleepQuality;
    @Schema(description = "睡眠质量文字")
    public String getSleepQualityText() {
        return SleepQualityType.toText(sleepQuality);
    }
    @Schema(description = "睡眠阶段", example = "core")
    private String sleepStage;
    @Schema(description = "睡眠阶段文字")
    public String getSleepStageText() {
        return SleepStageType.toText(sleepStage);
    }
    @Schema(description = "睡眠标签JSON", example = "[\"入睡顺利\"]")
    private String sleepTagsJson;

    public static SleepRecordVO from(SleepRecord e) {
        return SleepRecordVO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .recordDate(e.getRecordDate())
                .sleepTime(e.getSleepTime())
                .wakeTime(e.getWakeTime())
                .sleepMinutes(e.getSleepMinutes())
                .sleepQuality(e.getSleepQuality())
                .sleepStage(e.getSleepStage())
                .sleepTagsJson(e.getSleepTagsJson())
                .build();
    }
}
