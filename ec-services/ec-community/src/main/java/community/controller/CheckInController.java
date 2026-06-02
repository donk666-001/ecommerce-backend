package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.CheckInSubmitDTO;
import community.model.vo.CheckInSubmitVO;
import community.model.vo.CheckInTodayOverviewVO;
import community.service.CheckInService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/checkin")
@RequiredArgsConstructor
@Tag(name = "元气社区-每日打卡", description = "每日打卡概览与提交")
public class CheckInController {

    private final CheckInService checkInService;

    @GetMapping("/today")
    @Operation(summary = "今日打卡概览", description = "返回今日节气、打卡内容、完成状态和连续打卡天数")
    public Result<CheckInTodayOverviewVO> today(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.getTodayOverview(userId));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交今日打卡", description = "提交今日打卡内容并返回汇总结果")
    public Result<CheckInSubmitVO> submit(@RequestBody CheckInSubmitDTO dto) {
        return Result.success(checkInService.submitToday(dto));
    }
}
