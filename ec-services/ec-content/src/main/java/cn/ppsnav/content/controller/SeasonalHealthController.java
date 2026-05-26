package cn.ppsnav.content.controller;

import cn.ppsnav.content.service.CurrentSolarTermDataResponse;
import cn.ppsnav.content.service.SeasonalHealthQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/seasonal-health")
@RequiredArgsConstructor
public class SeasonalHealthController {

    private final SeasonalHealthQueryService seasonalHealthQueryService;

    @GetMapping("/current")
    public CurrentSolarTermDataResponse getCurrentSolarTermData() {
        return seasonalHealthQueryService.getCurrentSolarTermData();
    }

    @GetMapping("/by-name")
    public CurrentSolarTermDataResponse getSolarTermDataByName(@RequestParam("termName") String termName) {
        return seasonalHealthQueryService.getSolarTermDataByName(termName);
    }
}
