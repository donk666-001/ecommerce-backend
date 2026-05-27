package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.CurrentSolarTermVO;
import cn.ppsnav.content.service.SeasonalHealthQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/seasonal-health")
@RequiredArgsConstructor
@Tag(name = "养生智库-节气查询", description = "当前节气、按名称查询节气养生信息")
public class SeasonalHealthController {

    private final SeasonalHealthQueryService seasonalHealthQueryService;

    @GetMapping("/current")
    @Operation(summary = "获取当前节气养生数据", description = "根据当前时间自动匹配节气并返回节气主表、养生内容和食疗方")
    public Result<CurrentSolarTermVO> getCurrentSolarTermData() {
        return Result.success(seasonalHealthQueryService.getCurrentSolarTermData());
    }

    @GetMapping("/by-name")
    @Operation(summary = "按节气名称查询养生数据", description = "根据节气名称返回节气主表、养生内容和食疗方")
    public Result<CurrentSolarTermVO> getSolarTermDataByName(@RequestParam("termName") String termName) {
        return Result.success(seasonalHealthQueryService.getSolarTermDataByName(termName));
    }
}
