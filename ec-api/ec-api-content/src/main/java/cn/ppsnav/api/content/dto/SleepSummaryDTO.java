package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.util.List;

/**
 * 睡眠摘要 DTO（最近 7/30 天聚合结果）
 */
@Data
public class SleepSummaryDTO {

    /** 用户ID */
    private Long userId;

    /** 请求查询天数（7 或 30） */
    private Integer days;

    /** 实际覆盖有效数据的天数 */
    private Integer coveredDays;

    /** 平均睡眠分钟数 */
    private Integer averageSleepMinutes;

    /** 平均睡眠质量（1-5） */
    private Double averageQuality;

    /** 深睡比例（0-1） */
    private Double deepRatio;

    /** REM 睡眠比例（0-1） */
    private Double remRatio;

    /** 清醒次数累计 */
    private Integer awakeCount;

    /**
     * 睡眠趋势：UP / DOWN / STABLE
     * 数据不足时为 UNKNOWN
     */
    private String trend;

    /** 每日明细列表，按日期升序 */
    private List<SleepSummaryDailyDTO> dailyRecords;
}
