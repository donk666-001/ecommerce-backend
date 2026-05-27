package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class MenstrualDayDetailVO {
    LocalDate date;
    boolean hasRecord;
    Integer cyclePhase;
    Integer bodyStatus;
    Integer painLevel;
    List<BodyStatusItemVO> bodyStatuses;
    List<MenstrualHealthPlanVO> recommendations;

    @Value
    @Builder
    public static class BodyStatusItemVO {
        Integer bodyStatus;
        Integer painLevel;
    }

    @Value
    @Builder
    public static class MenstrualHealthPlanVO {
        Long id;
        Integer cyclePhase;
        String planName;
        String planContent;
        Integer sortOrder;
    }
}
