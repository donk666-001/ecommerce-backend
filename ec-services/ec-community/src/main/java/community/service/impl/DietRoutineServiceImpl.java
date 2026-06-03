package community.service.impl;

import cn.ppsnav.api.content.client.ContentSeasonalHealthFeignClient;
import cn.ppsnav.api.content.dto.SleepRecordDTO;
import cn.ppsnav.api.content.dto.WeeklySleepStatsDTO;
import cn.ppsnav.common.core.result.Result;
import community.mapper.DietDailyCalorieLimitMapper;
import community.mapper.DietRecordMapper;
import community.model.dto.DietDailyCalorieLimitSaveDTO;
import community.model.dto.DietRecordSaveDTO;
import community.model.entity.DietDailyCalorieLimit;
import community.model.entity.DietRecord;
import community.model.vo.DietDailyCalorieSummaryVO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;
import community.model.vo.LastNightSleepVO;
import community.model.vo.WeeklySleepTrendVO;
import community.service.DietRoutineService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DietRoutineServiceImpl implements DietRoutineService {

    private final ContentSeasonalHealthFeignClient contentSeasonalHealthFeignClient;
    private final DietRecordMapper dietRecordMapper;
    private final DietDailyCalorieLimitMapper dietDailyCalorieLimitMapper;

    @Override
    public DietSleepTrendVO getTodayTrend(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate today = LocalDate.now();
        LastNightSleepVO lastNightSleep = getLastNightSleepSummary(userId);
        WeeklySleepTrendVO weeklySleepTrend = getWeeklySleepTrend(userId);
        List<community.model.vo.DietRecordVO> todayDietRecords = listTodayDietRecords(userId);
        return DietSleepTrendVO.builder()
                .userId(userId)
                .queryDate(today)
                .lastNightSleep(lastNightSleep)
                .weeklySleepTrend(weeklySleepTrend)
                .routineAdvice(buildRoutineAdvice(lastNightSleep, weeklySleepTrend))
                .dietAdvice(buildDietAdvice(lastNightSleep, weeklySleepTrend, todayDietRecords))
                .todayDietCardText(buildTodayDietCardText(todayDietRecords, lastNightSleep, weeklySleepTrend))
                .dietRecords(todayDietRecords)
                .build();
    }

    @Override
    public LastNightSleepVO getLastNightSleepSummary(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate lastNightDate = LocalDate.now().minusDays(1);
        Result<List<SleepRecordDTO>> sleepResult = contentSeasonalHealthFeignClient.getSleepRecordsByDate(userId, lastNightDate);
        List<SleepRecordDTO> records = sleepResult == null ? List.of() : sleepResult.getData();
        return buildLastNightSleep(lastNightDate, records);
    }

    @Override
    public WeeklySleepTrendVO getWeeklySleepTrend(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        Result<WeeklySleepStatsDTO> weeklyResult = contentSeasonalHealthFeignClient.getWeeklySleepStats(userId);
        WeeklySleepStatsDTO weekly = weeklyResult == null ? null : weeklyResult.getData();
        return buildWeeklyTrend(weekly);
    }

    @Override
    @Transactional
    public DietRecordVO saveDietRecord(DietRecordSaveDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        validateMealType(dto.getMealType());
        validateDietType(dto.getDietType());

        LocalDate recordDate = dto.getRecordDate() == null ? LocalDate.now() : dto.getRecordDate();
        DietRecord record = dietRecordMapper.selectOne(new LambdaQueryWrapper<DietRecord>()
                .eq(DietRecord::getUserId, dto.getUserId())
                .eq(DietRecord::getRecordDate, recordDate)
                .eq(DietRecord::getMealType, dto.getMealType())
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
    public List<DietRecordVO> listTodayDietRecords(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate today = LocalDate.now();
        List<DietRecord> records = dietRecordMapper.selectList(new LambdaQueryWrapper<DietRecord>()
                .eq(DietRecord::getUserId, userId)
                .eq(DietRecord::getRecordDate, today)
                .isNull(DietRecord::getDeletedAt)
                .orderByAsc(DietRecord::getMealType));
        return records.stream().map(this::toVO).toList();
    }

    @Override
    public DietDailyCalorieSummaryVO getTodayCalorieSummary(Long userId) {
        if (userId == null) throw new IllegalArgumentException("userId 不能为空");
        LocalDate today = LocalDate.now();
        int totalCalories = dietRecordMapper.selectList(new LambdaQueryWrapper<DietRecord>()
                .eq(DietRecord::getUserId, userId)
                .eq(DietRecord::getRecordDate, today)
                .isNull(DietRecord::getDeletedAt)).stream().mapToInt(r -> r.getCalories() == null ? 0 : r.getCalories()).sum();
        DietDailyCalorieLimit limit = getOrCreateCalorieLimit(userId, today);
        int remaining = Math.max(limit.getCalorieLimit() - totalCalories, 0);
        boolean overLimit = totalCalories > limit.getCalorieLimit();
        String tipText = overLimit
                ? "今日摄入已超过上限，建议晚餐清淡些。"
                : "今日还可摄入 " + remaining + " 卡路里，建议保持均衡饮食。";
        return DietDailyCalorieSummaryVO.builder()
                .userId(userId)
                .date(today)
                .totalCalories(totalCalories)
                .calorieLimit(limit.getCalorieLimit())
                .remainingCalories(remaining)
                .overLimit(overLimit)
                .tipText(tipText)
                .build();
    }

    @Override
    @Transactional
    public DietDailyCalorieSummaryVO updateTodayCalorieLimit(DietDailyCalorieLimitSaveDTO dto) {
        if (dto == null || dto.getUserId() == null) throw new IllegalArgumentException("userId 不能为空");
        LocalDate date = dto.getLimitDate() == null ? LocalDate.now() : dto.getLimitDate();
        int calorieLimit = dto.getCalorieLimit() == null ? 1800 : dto.getCalorieLimit();
        if (calorieLimit <= 0) throw new IllegalArgumentException("calorieLimit 必须大于0");

        DietDailyCalorieLimit limit = getOrCreateCalorieLimit(dto.getUserId(), date);
        limit.setCalorieLimit(calorieLimit);
        dietDailyCalorieLimitMapper.updateById(limit);
        return getTodayCalorieSummary(dto.getUserId());
    }

    private LastNightSleepVO buildLastNightSleep(LocalDate sleepDate, List<SleepRecordDTO> records) {
        int totalMinutes = records.stream().mapToInt(r -> r.getSleepMinutes() == null ? 0 : r.getSleepMinutes()).sum();
        int avgMinutes = records.isEmpty() ? 0 : Math.round((float) totalMinutes / records.size());
        int quality = records.isEmpty() ? 3 : records.stream().mapToInt(r -> r.getSleepQuality() == null ? 3 : r.getSleepQuality()).max().orElse(3);
        String qualityText = switch (quality) {
            case 1 -> "很差";
            case 2 -> "较差";
            case 3 -> "一般";
            case 4 -> "较好";
            case 5 -> "很好";
            default -> "未知";
        };
        String stageText = records.isEmpty() ? "无记录" : "睡眠段数：" + records.size();
        String summary = records.isEmpty() ? "昨晚暂无睡眠记录" : "昨晚共记录 " + records.size() + " 段睡眠，总时长 " + totalMinutes + " 分钟";

        return LastNightSleepVO.builder()
                .sleepDate(sleepDate)
                .totalSleepMinutes(totalMinutes)
                .avgSleepMinutes(avgMinutes)
                .sleepQuality(quality)
                .sleepQualityText(qualityText)
                .sleepStageText(stageText)
                .sleepSummary(summary)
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

    private String buildRoutineAdvice(LastNightSleepVO sleep, WeeklySleepTrendVO weekly) {
        if (sleep.getTotalSleepMinutes() < 360) {
            return "昨晚睡眠不足，今天建议减少高强度活动，午后可短时补觉。";
        }
        if (sleep.getSleepQuality() <= 2) {
            return "昨晚睡眠质量偏低，今天建议早些收尾工作，晚间尽量 23 点前入睡。";
        }
        if (weekly.getAvgDiffFromLastWeek() < 0) {
            return "最近一周睡眠时长略有下降，今天建议保持规律作息并减少晚间刺激。";
        }
        return "昨晚睡眠状态尚可，今天适合保持稳定作息和适度运动。";
    }

    private String buildDietAdvice(LastNightSleepVO sleep, WeeklySleepTrendVO weekly, List<DietRecordVO> records) {
        boolean oily = records.stream().anyMatch(r -> Integer.valueOf(4).equals(r.getDietType()));
        if (sleep.getTotalSleepMinutes() < 360 || sleep.getSleepQuality() <= 2) {
            return "建议今天饮食清淡，少油少辣，多喝温水，午餐避免过饱。";
        }
        if (oily) {
            return "今天建议饮食偏清淡，减少油腻和重口味食物，晚餐尽量清爽。";
        }
        if (weekly.getAvgDiffFromLastWeek() < 0) {
            return "今天建议均衡饮食，增加优质蛋白和蔬菜，避免夜宵。";
        }
        return "今天建议保持均衡饮食，早餐吃好，晚餐七分饱。";
    }

    private String buildTodayDietCardText(List<DietRecordVO> records, LastNightSleepVO sleep, WeeklySleepTrendVO weekly) {
        int mealCount = records.size();
        boolean hasBreakfast = records.stream().anyMatch(r -> Integer.valueOf(1).equals(r.getMealType()));
        boolean hasDinner = records.stream().anyMatch(r -> Integer.valueOf(2).equals(r.getMealType()));
        boolean oily = records.stream().anyMatch(r -> Integer.valueOf(4).equals(r.getDietType()));
        boolean light = records.stream().allMatch(r -> Integer.valueOf(1).equals(r.getDietType()) || Integer.valueOf(2).equals(r.getDietType()));

        String mealText;
        if (hasBreakfast && hasDinner) mealText = "早餐晚餐已记录";
        else if (hasBreakfast) mealText = "早餐已记录";
        else if (hasDinner) mealText = "晚餐已记录";
        else mealText = "今日饮食待记录";

        String dietText = oily ? "饮食偏油腻" : (light ? "饮食偏清淡" : "饮食较均衡");
        String sleepText = sleep.getTotalSleepMinutes() < 360 ? "昨晚睡眠偏短" : (sleep.getSleepQuality() <= 2 ? "昨晚睡眠一般" : "昨晚睡眠尚可");

        if (mealCount == 0) {
            return sleepText + "，建议先从早餐和晚餐开始记录，保持清淡均衡。";
        }
        return mealText + "，" + dietText + "，" + sleepText + "，建议晚餐七分饱。";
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
            throw new IllegalArgumentException("mealType 必须为 1 或 2");
        }
    }

    private void validateDietType(Integer dietType) {
        if (dietType == null || dietType < 1 || dietType > 4) {
            throw new IllegalArgumentException("dietType 必须在 1~4 之间");
        }
    }

    private String mealTypeText(Integer mealType) {
        return switch (mealType) {
            case 1 -> "早餐";
            case 2 -> "晚餐";
            default -> "未知";
        };
    }

    private String dietTypeText(Integer dietType) {
        return switch (dietType) {
            case 1 -> "清淡";
            case 2 -> "均衡";
            case 3 -> "少油";
            case 4 -> "油腻";
            default -> "未知";
        };
    }

    private DietDailyCalorieLimit getOrCreateCalorieLimit(Long userId, LocalDate date) {
        DietDailyCalorieLimit limit = dietDailyCalorieLimitMapper.selectOne(new LambdaQueryWrapper<DietDailyCalorieLimit>()
                .eq(DietDailyCalorieLimit::getUserId, userId)
                .eq(DietDailyCalorieLimit::getLimitDate, date)
                .last("LIMIT 1"));
        if (limit == null) {
            limit = new DietDailyCalorieLimit();
            limit.setUserId(userId);
            limit.setLimitDate(date);
            limit.setCalorieLimit(1800);
            dietDailyCalorieLimitMapper.insert(limit);
        }
        return limit;
    }
}
