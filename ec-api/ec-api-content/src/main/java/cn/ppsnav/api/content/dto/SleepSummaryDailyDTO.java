package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 单日睡眠摘要（属于 SleepSummaryDTO 的日明细）
 */
@Data
public class SleepSummaryDailyDTO {

    /** 日期 */
    private LocalDate date;

    /** 当日总睡眠分钟数 */
    private Integer sleepMinutes;

    /** 当日睡眠质量均值（1-5） */
    private Double averageQuality;
}
