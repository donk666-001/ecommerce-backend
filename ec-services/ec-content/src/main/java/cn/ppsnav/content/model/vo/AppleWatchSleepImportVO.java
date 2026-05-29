package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "苹果手表睡眠导入返回")
public class AppleWatchSleepImportVO {
    @Schema(description = "导入条数", example = "3")
    private Long importedCount;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
}
