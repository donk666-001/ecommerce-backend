package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.enums.MenstrualBodyStatus;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.MenstrualPainLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "经期月历返回")
public class MenstrualCalendarVO {
    @Schema(description = "年份", example = "2026")
    private Integer year;
    @Schema(description = "月份", example = "5")
    private Integer month;
    @Schema(description = "月初日期", example = "2026-05-01")
    private LocalDate monthStart;
    @Schema(description = "月末日期", example = "2026-05-31")
    private LocalDate monthEnd;
    @Schema(description = "日历起始日期", example = "2026-04-27")
    private LocalDate calendarStart;
    @Schema(description = "日历结束日期", example = "2026-05-31")
    private LocalDate calendarEnd;
    @Schema(description = "每日数据列表")
    private List<DayVO> days;

    @Data
    @Builder
    public static class DayVO {
        @Schema(description = "记录ID", example = "100")
        private Long id;
        @Schema(description = "日期", example = "2026-05-28")
        private LocalDate date;
        @Schema(description = "是否属于当前月", example = "true")
        private Boolean currentMonth;
        @Schema(description = "当天是否有记录", example = "true")
        private Boolean hasRecord;
        @Schema(description = "月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期", example = "1")
        private Integer cyclePhase;
        @Schema(description = "身体状态：1=疲惫 2=腹胀 3=情绪波动 4=腰酸 5=痛经 6=乏力", example = "1")
        private Integer bodyStatus;
        @Schema(description = "疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重", example = "1")
        private Integer painLevel;
        @Schema(description = "日期标签", example = "月经期")
        private String dayLabel;

        @Schema(description = "阶段文字")
        public String getCyclePhaseText() {
            return MenstrualCyclePhase.toText(cyclePhase);
        }

        @Schema(description = "身体状态文字")
        public String getBodyStatusText() {
            return MenstrualBodyStatus.toText(bodyStatus);
        }

        @Schema(description = "疼痛程度文字")
        public String getPainLevelText() {
            return MenstrualPainLevel.toText(painLevel);
        }
    }
}
