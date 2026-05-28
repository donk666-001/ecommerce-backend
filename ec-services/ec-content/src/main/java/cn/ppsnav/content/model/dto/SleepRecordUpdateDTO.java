package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Schema(description = "修改睡眠记录请求")
public class SleepRecordUpdateDTO {
    @Schema(description = "记录ID", example = "12")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "睡眠开始时间(带时区)", example = "2026-05-27T00:12:00+08:00")
    private OffsetDateTime sleepTime;
    @Schema(description = "睡眠结束时间(带时区)", example = "2026-05-27T01:06:00+08:00")
    private OffsetDateTime wakeTime;
    @Schema(description = "睡眠质量，1~5", example = "5")
    private Integer sleepQuality;
    @Schema(description = "睡眠阶段：awake=清醒，core=浅睡/核心睡眠，deep=深睡，rem=快速眼动睡眠", example = "deep")
    private String sleepStage;
    @Schema(description = "睡眠标签JSON", example = "[\"多梦\"]")
    private String sleepTagsJson;
}
