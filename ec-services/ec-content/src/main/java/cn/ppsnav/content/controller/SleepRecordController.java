package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.AppleWatchSleepImportDTO;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.vo.AppleWatchSleepImportVO;
import cn.ppsnav.content.model.vo.SleepRecordVO;
import cn.ppsnav.content.model.vo.WeeklySleepStatsVO;
import cn.ppsnav.content.service.SleepRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/sleep-records")
@RequiredArgsConstructor
@Tag(name = "养生智库-睡眠记录", description = "睡眠记录新增、修改、查询今天、周统计、苹果手表导入")
public class SleepRecordController {

    private final SleepRecordService sleepRecordService;

    @PostMapping
    @Operation(summary = "新增睡眠记录", description = "记录睡眠开始、结束时间、睡眠阶段、睡眠质量和睡眠标签")
    public Result<SleepRecordVO> create(@RequestBody SleepRecordCreateDTO request) {
        return Result.success(sleepRecordService.createSleepRecord(request));
    }

    @PutMapping("/update")
    @Operation(summary = "修改睡眠记录", description = "根据 id 修改睡眠记录")
    public Result<SleepRecordVO> update(@RequestBody SleepRecordUpdateDTO request) {
        return Result.success(sleepRecordService.updateSleepRecord(request));
    }

    @GetMapping("/date")
    @Operation(summary = "按日期查询睡眠段", description = "根据用户 id 和日期查询当天所有睡眠段")
    public Result<List<SleepRecordVO>> byDate(@RequestParam("userId") Long userId,
                                              @RequestParam("date") LocalDate date) {
        return Result.success(sleepRecordService.getSleepRecordsByDate(userId, date));
    }

    @GetMapping("/weekly-stats")
    @Operation(summary = "查询本周睡眠统计", description = "根据用户 id 查询本周和上周的睡眠统计，统计所有睡眠段")
    public Result<WeeklySleepStatsVO> weeklyStats(@RequestParam("userId") Long userId) {
        return Result.success(sleepRecordService.getWeeklyStats(userId));
    }

    @PostMapping("/apple-watch/import")
    @Operation(summary = "导入苹果手表睡眠数据", description = "导入 watchOS 9+ 导出的分段睡眠数据")
    public Result<AppleWatchSleepImportVO> importAppleWatch(@RequestBody AppleWatchSleepImportDTO request) {
        return Result.success(sleepRecordService.importAppleWatchSleep(request));
    }
}
