package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SleepRecordDTO {
    private Long id;
    private Long userId;
    private LocalDate recordDate;
    private LocalDateTime sleepTime;
    private LocalDateTime wakeTime;
    private Integer sleepMinutes;
    private Integer sleepQuality;
    private String sleepStage;
    private String sleepTagsJson;
}
