package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.WaterTodayCupsUpdateDTO;
import community.model.dto.WaterTodayTargetUpdateDTO;
import community.model.vo.WaterTodayOverviewVO;
import community.service.WaterTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/water-tracking")
@RequiredArgsConstructor
@Tag(name = "元气社区-饮水追踪", description = "今日饮水总览、修改今日目标、修改已喝杯数")
public class WaterTrackingController {

    private final WaterTrackingService waterTrackingService;

    @GetMapping("/today")
    @Operation(summary = "今日饮水总览", description = "返回今日饮水目标、已喝杯数、进度和提示文案")
    public Result<WaterTodayOverviewVO> today(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(waterTrackingService.getTodayOverview(userId));
    }

    @PutMapping("/today/target")
    @Operation(summary = "修改今日目标", description = "修改今日饮水目标总量和每杯容量")
    public Result<WaterTodayOverviewVO> updateTarget(@RequestBody WaterTodayTargetUpdateDTO dto) {
        return Result.success(waterTrackingService.updateTodayTarget(dto));
    }

    @PutMapping("/today/cups")
    @Operation(summary = "修改今日已喝杯数", description = "修改今天已经喝了多少杯水")
    public Result<WaterTodayOverviewVO> updateCups(@RequestBody WaterTodayCupsUpdateDTO dto) {
        return Result.success(waterTrackingService.updateTodayCups(dto));
    }
}
