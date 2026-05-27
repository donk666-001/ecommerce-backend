package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class MenstrualDayDetailVO {
    private LocalDate date;
    private boolean hasRecord;
    private Integer cyclePhase;
    private Integer bodyStatus;
    private Integer painLevel;
    private List<BodyStatusItemVO> bodyStatuses;
    private List<MenstrualHealthPlanVO> recommendations;

    @Data
    @Builder
    public static class BodyStatusItemVO {
        private Integer bodyStatus;
        private Integer painLevel;
    }

    @Data
    @Builder
    public static class MenstrualHealthPlanVO {
        private Long id;
        private Integer cyclePhase;
        private String planName;
        private String planContent;
        private Integer sortOrder;
    }
}
