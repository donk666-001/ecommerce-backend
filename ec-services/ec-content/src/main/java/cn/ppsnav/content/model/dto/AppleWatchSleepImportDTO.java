package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Schema(description = "苹果手表睡眠数据导入请求")
public class AppleWatchSleepImportDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "导出时间(带时区)", example = "2026-05-27T10:00:00+08:00")
    private OffsetDateTime generatedAt;
    @Schema(description = "睡眠分段列表")
    private List<SleepSegmentDTO> sleepData;

    @Data
    @Schema(description = "苹果手表睡眠分段")
    public static class SleepSegmentDTO {
        @Schema(description = "开始时间(带时区)", example = "2026-05-27T00:12:00+08:00")
        private OffsetDateTime startTime;
        @Schema(description = "结束时间(带时区)", example = "2026-05-27T01:06:00+08:00")
        private OffsetDateTime endTime;
        @Schema(description = "睡眠阶段：awake=清醒，core=浅睡/核心睡眠，deep=深睡，rem=快速眼动睡眠", example = "core")
        private String type;
    }
}
