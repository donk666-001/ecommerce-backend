package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class MenstrualPredictVO {
    Long userId;
    LocalDate lastPeriodStartDate;
    LocalDate predictedNextPeriodStartDate;
    LocalDate predictedNextPeriodEndDate;
    Integer averageCycleDays;
    Integer averagePeriodDays;
    String confidenceLevel;
    Double confidenceScore;
    List<CycleHistoryVO> historyCycles;

    @Value
    @Builder
    public static class CycleHistoryVO {
        LocalDate startDate;
        Integer cycleDays;
    }
}
