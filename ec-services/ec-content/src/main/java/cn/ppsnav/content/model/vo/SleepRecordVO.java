package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.SleepRecord;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class SleepRecordVO {
    private Long id;
    private Long userId;
    private LocalDate recordDate;
    private LocalDateTime sleepTime;
    private LocalDateTime wakeTime;
    private Integer sleepMinutes;
    private Integer sleepQuality;
    private String sleepStage;
    private String sleepTagsJson;

    public static SleepRecordVO from(SleepRecord e) {
        return SleepRecordVO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .recordDate(e.getRecordDate())
                .sleepTime(e.getSleepTime())
                .wakeTime(e.getWakeTime())
                .sleepMinutes(e.getSleepMinutes())
                .sleepQuality(e.getSleepQuality())
                .sleepStage(e.getSleepStage())
                .sleepTagsJson(e.getSleepTagsJson())
                .build();
    }
}
