package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "今日打卡提交返回")
public class CheckInSubmitVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "打卡日期", example = "2026-06-01")
    private LocalDate checkinDate;

    @Schema(description = "是否提交成功")
    private Boolean success;

    @Schema(description = "是否完成当天全部任务")
    private Boolean completed;

    @Schema(description = "完成项数", example = "4")
    private Integer completedCount;

    @Schema(description = "总任务数", example = "6")
    private Integer totalCount;

    @Schema(description = "总分", example = "60")
    private Integer totalScore;

    @Schema(description = "明细结果")
    private List<ItemVO> items;

    @Data
    @Builder
    public static class ItemVO {
        private String taskCode;
        private String targetTitle;
        private String content;
        private Integer targetValue;
        private Integer currentValue;
        private Integer status;
        private Boolean completed;
        private Integer score;
    }
}
