package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class MenstrualRecordCreateVO {
    private Long userId;
    private LocalDate recordDate;
    private Integer cyclePhase;
    private List<BodyStatusItemVO> bodyStatuses;

    @Data
    @Builder
    public static class BodyStatusItemVO {
        private Integer bodyStatus;
        private Integer painLevel;
    }
}
