package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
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
    @Schema(description = "月初日期")
    private LocalDate monthStart;
    @Schema(description = "月末日期")
    private LocalDate monthEnd;
    @Schema(description = "日历起始日期")
    private LocalDate calendarStart;
    @Schema(description = "日历结束日期")
    private LocalDate calendarEnd;
    @Schema(description = "每日数据列表")
    private List<DayVO> days;

    @Data
    @Builder
    public static class DayVO {
        private LocalDate date;
        private Boolean currentMonth;
        private Boolean hasRecord;
        private Integer cyclePhase;
        private Integer bodyStatus;
        private Integer painLevel;
        private String dayLabel;
        @Schema(description = "阶段文字")
        public String getCyclePhaseText() {
            return MenstrualCyclePhase.toText(cyclePhase);
        }
    }
}
