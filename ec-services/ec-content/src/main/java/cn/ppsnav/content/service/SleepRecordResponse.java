package cn.ppsnav.content.service;

import cn.ppsnav.content.model.entity.SleepRecord;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Value
@Builder
public class SleepRecordResponse {
    Long id;
    Long userId;
    LocalDate recordDate;
    LocalDateTime sleepTime;
    LocalDateTime wakeTime;
    Integer sleepMinutes;
    Integer sleepQuality;
    String sleepTagsJson;

    public static SleepRecordResponse from(SleepRecord e) {
        return SleepRecordResponse.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .recordDate(e.getRecordDate())
                .sleepTime(e.getSleepTime())
                .wakeTime(e.getWakeTime())
                .sleepMinutes(e.getSleepMinutes())
                .sleepQuality(e.getSleepQuality())
                .sleepTagsJson(e.getSleepTagsJson())
                .build();
    }
}
