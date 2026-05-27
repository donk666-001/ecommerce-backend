package cn.ppsnav.content.controller;

import cn.ppsnav.content.service.SleepRecordRequest;
import cn.ppsnav.content.service.SleepRecordResponse;
import cn.ppsnav.content.service.SleepRecordService;
import cn.ppsnav.content.service.WeeklySleepStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sleep-records")
@RequiredArgsConstructor
public class SleepRecordController {

    private final SleepRecordService sleepRecordService;

    @PostMapping
    public SleepRecordResponse create(@RequestBody SleepRecordRequest request) {
        return sleepRecordService.createSleepRecord(request);
    }

    @PutMapping("/update")
    public SleepRecordResponse update(@RequestBody SleepRecordRequest request) {
        return sleepRecordService.updateSleepRecord(request);
    }

    @GetMapping("/today")
    public SleepRecordResponse today(@RequestParam("userId") Long userId) {
        return sleepRecordService.getTodaySleepRecord(userId);
    }

    @GetMapping("/weekly-stats")
    public WeeklySleepStatsResponse weeklyStats(@RequestParam("userId") Long userId) {
        return sleepRecordService.getWeeklyStats(userId);
    }
}
