package cn.ppsnav.content.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SleepRecordUpdateDTO {
    private Long id;
    private Long userId;
    private LocalDateTime sleepTime;
    private LocalDateTime wakeTime;
    private Integer sleepQuality;
    private String sleepStage;
    private String sleepTagsJson;
}
