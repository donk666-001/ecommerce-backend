package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "本周打卡返回")
public class CheckInWeekVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "本周开始日期", example = "2026-06-01")
    private LocalDate weekStart;

    @Schema(description = "本周结束日期", example = "2026-06-07")
    private LocalDate weekEnd;

    @Schema(description = "本周完成天数", example = "5")
    private Integer completedDays;

    @Schema(description = "本周总分", example = "40")
    private Integer totalScore;

    @Schema(description = "每日打卡明细")
    private List<DayVO> days;

    @Data
    @Builder
    public static class DayVO {
        @Schema(description = "日期", example = "2026-06-01")
        private LocalDate date;

        @Schema(description = "是否有打卡记录")
        private Boolean hasRecord;

        @Schema(description = "是否完成")
        private Boolean completed;

        @Schema(description = "完成状态文本", example = "已完成")
        private String completedText;

        @Schema(description = "总分", example = "10")
        private Integer totalScore;

        @Schema(description = "心情")
        private Integer mood;

        @Schema(description = "心情文字")
        private String moodText;
    }
}
