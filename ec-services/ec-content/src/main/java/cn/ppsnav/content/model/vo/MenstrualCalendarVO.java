package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class MenstrualCalendarVO {
    Integer year;
    Integer month;
    LocalDate monthStart;
    LocalDate monthEnd;
    LocalDate calendarStart;
    LocalDate calendarEnd;
    List<DayVO> days;

    @Value
    @Builder
    public static class DayVO {
        LocalDate date;
        boolean currentMonth;
        boolean hasRecord;
        Integer cyclePhase;
        Integer bodyStatus;
        Integer painLevel;
        String dayLabel;
    }
}
