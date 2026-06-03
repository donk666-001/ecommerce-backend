package community.service;

import community.model.dto.DietDailyCalorieLimitSaveDTO;
import community.model.dto.DietRecordSaveDTO;
import community.model.vo.DietDailyCalorieSummaryVO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;
import community.model.vo.LastNightSleepVO;
import community.model.vo.WeeklySleepTrendVO;

import java.util.List;

public interface DietRoutineService {
    DietSleepTrendVO getTodayTrend(Long userId);

    LastNightSleepVO getLastNightSleepSummary(Long userId);

    WeeklySleepTrendVO getWeeklySleepTrend(Long userId);

    DietRecordVO saveDietRecord(DietRecordSaveDTO dto);

    List<DietRecordVO> listTodayDietRecords(Long userId);

    DietDailyCalorieSummaryVO getTodayCalorieSummary(Long userId);

    DietDailyCalorieSummaryVO updateTodayCalorieLimit(DietDailyCalorieLimitSaveDTO dto);
}
