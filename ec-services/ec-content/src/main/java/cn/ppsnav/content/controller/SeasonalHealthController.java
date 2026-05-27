package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.CurrentSolarTermVO;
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
    public Result<CurrentSolarTermVO> getCurrentSolarTermData() {
        return Result.success(seasonalHealthQueryService.getCurrentSolarTermData());
    }

    @GetMapping("/by-name")
    public Result<CurrentSolarTermVO> getSolarTermDataByName(@RequestParam("termName") String termName) {
        return Result.success(seasonalHealthQueryService.getSolarTermDataByName(termName));
    }
}
