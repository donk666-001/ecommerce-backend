package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "今日打卡概览返回")
public class CheckInTodayOverviewVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "统计日期", example = "2026-06-01")
    private LocalDate date;

    @Schema(description = "当前节气")
    private SolarTermVO solarTerm;

    @Schema(description = "今日是否已完成")
    private Boolean completed;

    @Schema(description = "今日心情，1=愉悦 2=平静 3=一般 4=疲惫 5=低落", example = "3")
    private Integer mood;

    @Schema(description = "今日心情文字", example = "一般")
    private String moodText;

    @Schema(description = "连续打卡天数", example = "7")
    private Integer streakDays;

    @Schema(description = "今日总分", example = "60")
    private Integer totalScore;

    @Schema(description = "已完成项数", example = "4")
    private Integer completedCount;

    @Schema(description = "总任务数", example = "6")
    private Integer totalCount;

    @Schema(description = "今日打卡内容")
    private List<DailyContentVO> dailyContents;

    @Data
    @Builder
    public static class DailyContentVO {
        @Schema(description = "目标标题", example = "早起")
        private String targetTitle;

        @Schema(description = "内容", example = "7:00 前起床并打卡")
        private String content;

        @Schema(description = "状态，1=完成，0=未完成", example = "1")
        private Integer status;
    }
}
