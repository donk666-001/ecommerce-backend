package cn.ppsnav.api.content.client;

import cn.ppsnav.api.content.dto.CurrentSolarTermDTO;
import cn.ppsnav.api.content.dto.SleepRecordDTO;
import cn.ppsnav.api.content.dto.WeeklySleepStatsDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@FeignClient(name = "ec-content", contextId = "contentSeasonalHealthFeignClient", path = "/seasonal-health")
public interface ContentSeasonalHealthFeignClient {

    @GetMapping("/current")
    Result<CurrentSolarTermDTO> getCurrentSolarTermData();

    @GetMapping("/sleep-records/date")
    Result<List<SleepRecordDTO>> getSleepRecordsByDate(@RequestParam("userId") Long userId,
                                                       @RequestParam("date") LocalDate date);

    @GetMapping("/sleep-records/weekly-stats")
    Result<WeeklySleepStatsDTO> getWeeklySleepStats(@RequestParam("userId") Long userId);
}
