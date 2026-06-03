package community.service.impl;

import cn.ppsnav.api.content.client.ContentSeasonalHealthFeignClient;
import cn.ppsnav.api.content.dto.SleepRecordDTO;
import cn.ppsnav.api.content.dto.WeeklySleepStatsDTO;
import cn.ppsnav.common.core.result.Result;
import community.mapper.DietRecordMapper;
import community.model.dto.DietRecordSaveDTO;
import community.model.entity.DietRecord;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;
import community.model.vo.LastNightSleepVO;
import community.model.vo.WeeklySleepTrendVO;
import community.service.DietService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DietServiceImpl implements DietService {

    private final ContentSeasonalHealthFeignClient contentSeasonalHealthFeignClient;
    private final DietRecordMapper dietRecordMapper;

    @Override
    @Transactional
    public DietRecordVO saveDietRecord(DietRecordSaveDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate recordDate = dto.getRecordDate() == null ? LocalDate.now() : dto.getRecordDate();
        validateMealType(dto.getMealType());
        validateDietType(dto.getDietType());

        DietRecord record = dietRecordMapper.selectOne(new LambdaQueryWrapper<DietRecord>()
                .eq(DietRecord::getUserId, dto.getUserId())
                .eq(DietRecord::getRecordDate, recordDate)
                .eq(DietRecord::getMealType, dto.getMealType())
                .isNull(DietRecord::getDeletedAt)
                .last("LIMIT 1"));

        if (record == null) {
            record = new DietRecord();
            record.setUserId(dto.getUserId());
            record.setRecordDate(recordDate);
            record.setMealType(dto.getMealType());
            record.setContent(dto.getContent());
            record.setDietType(dto.getDietType());
            record.setCalories(dto.getCalories() == null ? 0 : dto.getCalories());
            dietRecordMapper.insert(record);
        } else {
            record.setContent(dto.getContent());
            record.setDietType(dto.getDietType());
            record.setCalories(dto.getCalories() == null ? 0 : dto.getCalories());
            dietRecordMapper.updateById(record);
        }

        return toVO(record);
    }

    @Override
    public List<DietRecordVO> listDietRecords(Long userId, LocalDate date) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate queryDate = date == null ? LocalDate.now() : date;
        return dietRecordMapper.selectList(new LambdaQueryWrapper<DietRecord>()
                        .eq(DietRecord::getUserId, userId)
                        .eq(DietRecord::getRecordDate, queryDate)
                        .isNull(DietRecord::getDeletedAt)
                        .orderByAsc(DietRecord::getMealType))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional
    public DietRecordVO deleteDietRecord(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        DietRecord record = dietRecordMapper.selectOne(new LambdaQueryWrapper<DietRecord>()
                .eq(DietRecord::getId, id)
                .eq(DietRecord::getUserId, userId)
                .isNull(DietRecord::getDeletedAt)
                .last("LIMIT 1"));
        if (record == null) {
            throw new IllegalArgumentException("饮食记录不存在或无权限删除");
        }

        record.setDeletedAt(LocalDateTime.now());
        dietRecordMapper.updateById(record);
        return toVO(record);
    }

    @Override
    public DietSleepTrendVO getSleepTrend(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        Result<List<SleepRecordDTO>> lastNightResult = contentSeasonalHealthFeignClient.getSleepRecordsByDate(userId, yesterday);
        List<SleepRecordDTO> lastNightRecords = lastNightResult == null || lastNightResult.getData() == null ? List.of() : lastNightResult.getData();

        Result<WeeklySleepStatsDTO> weeklyResult = contentSeasonalHealthFeignClient.getWeeklySleepStats(userId);
        WeeklySleepStatsDTO weekly = weeklyResult == null ? null : weeklyResult.getData();

        LastNightSleepVO summary = buildLastNightSummary(yesterday, lastNightRecords);
        WeeklySleepTrendVO weeklyTrend = buildWeeklyTrend(weekly);
        List<DietSleepTrendVO.DaySleepVO> days = weeklyTrend.getCurrentWeekRecords() == null ? List.of() : weeklyTrend.getCurrentWeekRecords().stream()
                .map(d -> DietSleepTrendVO.DaySleepVO.builder()
                        .date(d.getRecordDate())
                        .totalMinutes(d.getSleepMinutes())
                        .segmentCount(0)
                        .avgQuality(0)
                        .build())
                .toList();

        double avgMinutes = weeklyTrend.getCurrentWeekAverageSleepMinutes() == null ? 0D : weeklyTrend.getCurrentWeekAverageSleepMinutes();

        String adviceTitle;
        String adviceDesc;
        if (summary.getTotalSleepMinutes() < 360) {
            adviceTitle = "建议早点休息";
            adviceDesc = "昨晚睡眠不足，建议今晚提前入睡，减少熬夜和电子屏幕刺激。";
        } else if (avgMinutes < 420) {
            adviceTitle = "建议延长睡眠";
            adviceDesc = "本周平均睡眠时间偏短，建议固定作息并保证 7 小时以上睡眠。";
        } else {
            adviceTitle = "睡眠趋势稳定";
            adviceDesc = "最近睡眠整体较稳定，继续保持规律作息即可。";
        }

        return DietSleepTrendVO.builder()
                .userId(userId)
                .queryDate(today)
                .startDate(weeklyTrend.getWeekStart())
                .endDate(weeklyTrend.getWeekEnd())
                .lastNightSleep(summary)
                .weeklySleepTrend(weeklyTrend)
                .days(days)
                .avgMinutes(avgMinutes)
                .adviceTitle(adviceTitle)
                .adviceDesc(adviceDesc)
                .build();
    }

    private LastNightSleepVO buildLastNightSummary(LocalDate date, List<SleepRecordDTO> records) {
        if (records == null || records.isEmpty()) {
            return LastNightSleepVO.builder()
                    .sleepDate(date)
                    .totalSleepMinutes(0)
                    .avgSleepMinutes(0)
                    .sleepQuality(0)
                    .sleepQualityText("无数据")
                    .sleepStageText("无数据")
                    .sleepSummary("昨晚无睡眠记录")
                    .build();
        }
        int totalMinutes = records.stream().mapToInt(r -> r.getSleepMinutes() == null ? 0 : r.getSleepMinutes()).sum();
        int avgQuality = (int) Math.round(records.stream().mapToInt(r -> r.getSleepQuality() == null ? 0 : r.getSleepQuality()).average().orElse(0));
        String stageText = records.stream().findFirst().map(r -> r.getSleepStage() == null ? "未知" : r.getSleepStage()).orElse("未知");
        return LastNightSleepVO.builder()
                .sleepDate(date)
                .totalSleepMinutes(totalMinutes)
                .avgSleepMinutes(records.isEmpty() ? 0 : totalMinutes / records.size())
                .sleepQuality(avgQuality)
                .sleepQualityText(switch (avgQuality) {
                    case 5 -> "极好";
                    case 4 -> "良好";
                    case 3 -> "一般";
                    case 2 -> "较差";
                    case 1 -> "很差";
                    default -> "无数据";
                })
                .sleepStageText(stageText)
                .sleepSummary("昨晚共记录 " + records.size() + " 段睡眠，总时长 " + totalMinutes + " 分钟")
                .build();
    }

    private WeeklySleepTrendVO buildWeeklyTrend(WeeklySleepStatsDTO weekly) {
        if (weekly == null) {
            return WeeklySleepTrendVO.builder()
                    .weekStart(null)
                    .weekEnd(null)
                    .currentWeekRecords(List.of())
                    .lastWeekRecords(List.of())
                    .currentWeekAverageSleepMinutes(0)
                    .lastWeekAverageSleepMinutes(0)
                    .avgDiffFromLastWeek(0)
                    .currentWeekTotalSleepMinutes(0)
                    .lastWeekTotalSleepMinutes(0)
                    .build();
        }
        return WeeklySleepTrendVO.builder()
                .weekStart(weekly.getWeekStart())
                .weekEnd(weekly.getWeekEnd())
                .currentWeekRecords(weekly.getCurrentWeekRecords().stream().map(r -> WeeklySleepTrendVO.DailySleepVO.builder()
                        .recordDate(r.getRecordDate())
                        .sleepMinutes(r.getSleepMinutes())
                        .build()).toList())
                .lastWeekRecords(weekly.getLastWeekRecords().stream().map(r -> WeeklySleepTrendVO.DailySleepVO.builder()
                        .recordDate(r.getRecordDate())
                        .sleepMinutes(r.getSleepMinutes())
                        .build()).toList())
                .currentWeekAverageSleepMinutes(weekly.getCurrentWeekAverageSleepMinutes())
                .lastWeekAverageSleepMinutes(weekly.getLastWeekAverageSleepMinutes())
                .avgDiffFromLastWeek(weekly.getAvgDiffFromLastWeek())
                .currentWeekTotalSleepMinutes(weekly.getCurrentWeekTotalSleepMinutes())
                .lastWeekTotalSleepMinutes(weekly.getLastWeekTotalSleepMinutes())
                .build();
    }

    private DietRecordVO toVO(DietRecord record) {
        return DietRecordVO.builder()
                .id(record.getId())
                .userId(record.getUserId())
                .recordDate(record.getRecordDate())
                .mealType(record.getMealType())
                .mealTypeText(mealTypeText(record.getMealType()))
                .content(record.getContent())
                .dietType(record.getDietType())
                .dietTypeText(dietTypeText(record.getDietType()))
                .calories(record.getCalories())
                .build();
    }

    private void validateMealType(Integer mealType) {
        if (mealType == null || mealType < 1 || mealType > 2) {
            throw new IllegalArgumentException("mealType 必须是 1 或 2");
        }
    }

    private void validateDietType(Integer dietType) {
        if (dietType == null || dietType < 1 || dietType > 4) {
            throw new IllegalArgumentException("dietType 必须在 1~4 之间");
        }
    }

    private String mealTypeText(Integer mealType) {
        return mealType != null && mealType == 2 ? "晚餐" : "早餐";
    }

    private String dietTypeText(Integer dietType) {
        return switch (dietType == null ? 0 : dietType) {
            case 1 -> "清淡";
            case 2 -> "均衡";
            case 3 -> "少油";
            case 4 -> "油腻";
            default -> "未知";
        };
    }
}
