package cn.ppsnav.content.model.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class MenstrualRecordCreateDTO {
    private Long userId;
    private LocalDate recordDate;
    private Integer cyclePhase;
    private List<BodyStatusItemDTO> bodyStatuses;

    @Data
    public static class BodyStatusItemDTO {
        private Integer bodyStatus;
        private Integer painLevel;
    }
}
