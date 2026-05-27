package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class MenstrualCalendarVO {
    private Integer year;
    private Integer month;
    private LocalDate monthStart;
    private LocalDate monthEnd;
    private LocalDate calendarStart;
    private LocalDate calendarEnd;
    private List<DayVO> days;

    @Data
    @Builder
    public static class DayVO {
        private LocalDate date;
        private boolean currentMonth;
        private boolean hasRecord;
        private Integer cyclePhase;
        private Integer bodyStatus;
        private Integer painLevel;
        private String dayLabel;
    }
}
