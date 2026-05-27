package cn.ppsnav.content.service;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SleepRecordRequest {
    private Long id;
    private Long userId;
    private LocalDateTime sleepTime;
    private LocalDateTime wakeTime;
    private Integer sleepQuality;
    private String sleepTagsJson;
}
