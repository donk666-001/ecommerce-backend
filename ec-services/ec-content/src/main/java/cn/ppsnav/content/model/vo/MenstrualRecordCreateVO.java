package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class MenstrualRecordCreateVO {
    Long userId;
    LocalDate recordDate;
    Integer cyclePhase;
    List<BodyStatusItemVO> bodyStatuses;

    @Value
    @Builder
    public static class BodyStatusItemVO {
        Integer bodyStatus;
        Integer painLevel;
    }
}
