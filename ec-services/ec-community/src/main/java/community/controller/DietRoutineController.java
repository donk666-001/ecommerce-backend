package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.DietDailyCalorieLimitSaveDTO;
import community.model.dto.DietRecordSaveDTO;
import community.model.vo.DietDailyCalorieSummaryVO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;
import community.model.vo.LastNightSleepVO;
import community.model.vo.WeeklySleepTrendVO;
import community.service.DietRoutineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/diet-routine")
@RequiredArgsConstructor
@Tag(name = "元气社区-饮食作息", description = "饮食作息概览、饮食记录、睡眠趋势与卡路里管理")
public class DietRoutineController {

    private final DietRoutineService dietRoutineService;

    @GetMapping("/today")
    @Operation(summary = "今日饮食作息概览", description = "返回昨晚睡眠摘要、近7日睡眠趋势、今日饮食与作息建议")
    public Result<DietSleepTrendVO> today(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietRoutineService.getTodayTrend(userId));
    }

    @GetMapping("/sleep/last-night")
    @Operation(summary = "昨晚睡眠摘要", description = "单独获取昨晚睡眠摘要")
    public Result<LastNightSleepVO> lastNightSleep(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietRoutineService.getLastNightSleepSummary(userId));
    }

    @GetMapping("/sleep/weekly-trend")
    @Operation(summary = "近7日睡眠趋势", description = "单独获取近7日睡眠趋势")
    public Result<WeeklySleepTrendVO> weeklyTrend(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietRoutineService.getWeeklySleepTrend(userId));
    }

    @PostMapping("/record")
    @Operation(summary = "保存饮食记录", description = "新增或修改用户的早餐/晚餐记录")
    public Result<DietRecordVO> saveRecord(@RequestBody DietRecordSaveDTO dto) {
        return Result.success(dietRoutineService.saveDietRecord(dto));
    }

    @GetMapping("/records/today")
    @Operation(summary = "查询今日饮食记录", description = "查询用户今天的饮食记录列表")
    public Result<List<DietRecordVO>> todayRecords(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietRoutineService.listTodayDietRecords(userId));
    }

    @GetMapping("/calorie/today")
    @Operation(summary = "今日饮食总卡路里", description = "统计今天的饮食总卡路里、上限和剩余量")
    public Result<DietDailyCalorieSummaryVO> calorieToday(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietRoutineService.getTodayCalorieSummary(userId));
    }

    @PutMapping("/calorie/limit")
    @Operation(summary = "设置卡路里上限", description = "设置今天的卡路里上限")
    public Result<DietDailyCalorieSummaryVO> updateCalorieLimit(@RequestBody DietDailyCalorieLimitSaveDTO dto) {
        return Result.success(dietRoutineService.updateTodayCalorieLimit(dto));
    }
}
