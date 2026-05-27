package cn.ppsnav.content.model.dto;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class AppleWatchSleepImportDTO {
    private Long userId;
    private OffsetDateTime generatedAt;
    private List<SleepSegmentDTO> sleepData;

    @Data
    public static class SleepSegmentDTO {
        private OffsetDateTime startTime;
        private OffsetDateTime endTime;
        /**
         * awake / core / deep / rem
         */
        private String type;
    }
}
