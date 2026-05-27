package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.SleepRecord;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Value
@Builder
public class SleepRecordVO {
    Long id;
    Long userId;
    LocalDate recordDate;
    LocalDateTime sleepTime;
    LocalDateTime wakeTime;
    Integer sleepMinutes;
    Integer sleepQuality;
    String sleepTagsJson;

    public static SleepRecordVO from(SleepRecord e) {
        return SleepRecordVO.builder()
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
