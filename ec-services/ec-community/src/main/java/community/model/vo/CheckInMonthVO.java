package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "月历打卡详情返回")
public class CheckInMonthVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "统计月份", example = "2026-06-01")
    private LocalDate month;

    @Schema(description = "本月完成打卡天数", example = "18")
    private Integer completedDays;

    @Schema(description = "本月总分", example = "180")
    private Integer totalScore;

    @Schema(description = "月历天数据")
    private List<DayVO> days;

    @Data
    @Builder
    public static class DayVO {
        @Schema(description = "日期", example = "2026-06-01")
        private LocalDate date;

        @Schema(description = "是否有记录")
        private Boolean hasRecord;

        @Schema(description = "是否完成")
        private Boolean completed;

        @Schema(description = "完成状态文本", example = "已完成")
        private String completedText;

        @Schema(description = "总分", example = "20")
        private Integer totalScore;

        @Schema(description = "心情，1=愉悦 2=平静 3=一般 4=疲惫 5=低落", example = "3")
        private Integer mood;

        @Schema(description = "心情文字", example = "一般")
        private String moodText;
    }
}
