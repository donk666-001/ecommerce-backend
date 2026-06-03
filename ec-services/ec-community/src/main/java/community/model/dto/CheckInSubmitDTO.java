package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "今日打卡提交请求")
public class CheckInSubmitDTO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "打卡日期", example = "2026-06-01")
    private LocalDate checkinDate;

    @Schema(description = "打卡明细列表")
    private List<ItemDTO> items;

    @Data
    @Schema(description = "单项打卡内容")
    public static class ItemDTO {
        @Schema(description = "任务编码", example = "early_rise")
        private String taskCode;

        @Schema(description = "目标标题", example = "早起")
        private String targetTitle;

        @Schema(description = "内容", example = "7:00 前起床并打卡")
        private String content;

        @Schema(description = "状态，1=完成，0=未完成", example = "1")
        private Integer status;

        @Schema(description = "目标值", example = "1")
        private Integer targetValue;

        @Schema(description = "当前值", example = "1")
        private Integer currentValue;
    }
}
