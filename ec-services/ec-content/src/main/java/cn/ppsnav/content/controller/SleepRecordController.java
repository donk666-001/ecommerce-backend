package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.dto.WeeklySleepStatsQueryDTO;
import cn.ppsnav.content.model.vo.SleepRecordVO;
import cn.ppsnav.content.model.vo.WeeklySleepStatsVO;
import cn.ppsnav.content.service.SleepRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sleep-records")
@RequiredArgsConstructor
public class SleepRecordController {

    private final SleepRecordService sleepRecordService;

    @PostMapping
    public Result<SleepRecordVO> create(@RequestBody SleepRecordCreateDTO request) {
        return Result.success(sleepRecordService.createSleepRecord(request));
    }

    @PutMapping("/update")
    public Result<SleepRecordVO> update(@RequestBody SleepRecordUpdateDTO request) {
        return Result.success(sleepRecordService.updateSleepRecord(request));
    }

    @GetMapping("/today")
    public Result<SleepRecordVO> today(@RequestParam("userId") Long userId) {
        WeeklySleepStatsQueryDTO dto = new WeeklySleepStatsQueryDTO();
        dto.setUserId(userId);
        return Result.success(sleepRecordService.getTodaySleepRecord(dto));
    }

    @GetMapping("/weekly-stats")
    public Result<WeeklySleepStatsVO> weeklyStats(@RequestParam("userId") Long userId) {
        WeeklySleepStatsQueryDTO dto = new WeeklySleepStatsQueryDTO();
        dto.setUserId(userId);
        return Result.success(sleepRecordService.getWeeklyStats(dto));
    }
}
