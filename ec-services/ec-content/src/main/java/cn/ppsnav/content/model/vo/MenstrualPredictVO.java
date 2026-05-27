package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class MenstrualPredictVO {
    private Long userId;
    private LocalDate lastPeriodStartDate;
    private LocalDate predictedNextPeriodStartDate;
    private LocalDate predictedNextPeriodEndDate;
    private Integer averageCycleDays;
    private Integer averagePeriodDays;
    private String confidenceLevel;
    private Double confidenceScore;
    private List<CycleHistoryVO> historyCycles;

    @Data
    @Builder
    public static class CycleHistoryVO {
        private LocalDate startDate;
        private Integer cycleDays;
    }
}
