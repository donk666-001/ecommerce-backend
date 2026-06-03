package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.CheckInDailyContentSaveDTO;
import community.model.dto.CheckInMonthQueryDTO;
import community.model.dto.CheckInMoodSaveDTO;
import community.model.dto.CheckInWeekQueryDTO;
import community.model.vo.CheckInDailyContentVO;
import community.model.vo.CheckInMilestoneVO;
import community.model.vo.CheckInMonthVO;
import community.model.vo.CheckInMoodVO;
import community.model.vo.CheckInTodayOverviewVO;
import community.model.vo.CheckInWeekVO;
import community.service.CheckInService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/checkin")
@RequiredArgsConstructor
@Tag(name = "元气社区-每日打卡", description = "每日打卡概览、提交、心情管理、周统计、月历统计与里程碑")
public class CheckInController {

    private final CheckInService checkInService;

    @GetMapping("/today")
    @Operation(summary = "今日打卡概览", description = "返回今日节气、打卡内容、完成状态和连续打卡天数")
    public Result<CheckInTodayOverviewVO> today(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.getTodayOverview(userId));
    }

    @PostMapping("/mood")
    @Operation(summary = "新增/修改今日打卡心情", description = "新增或修改当天的打卡心情，支持重复提交覆盖")
    public Result<CheckInMoodVO> saveMood(@RequestBody CheckInMoodSaveDTO dto) {
        return Result.success(checkInService.saveTodayMood(dto));
    }

    @DeleteMapping("/mood")
    @Operation(summary = "删除今日打卡心情", description = "直接删除当天心情记录，恢复默认心情")
    public Result<CheckInMoodVO> deleteMood(@Parameter(description = "用户ID") @RequestParam Long userId,
                                            @Parameter(description = "日期，不传默认今天") @RequestParam(required = false) String date) {
        java.time.LocalDate targetDate = date == null || date.isBlank() ? null : java.time.LocalDate.parse(date);
        return Result.success(checkInService.deleteTodayMood(userId, targetDate));
    }

    @GetMapping("/daily-content")
    @Operation(summary = "查询打卡清单", description = "查询用户当前有效的打卡清单")
    public Result<List<CheckInDailyContentVO>> listDailyContent(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.listDailyContent(userId));
    }

    @PostMapping("/daily-content")
    @Operation(summary = "新增或修改打卡清单内容", description = "id 为空时新增，id 不为空时修改")
    public Result<CheckInDailyContentVO> saveDailyContent(@RequestBody CheckInDailyContentSaveDTO dto) {
        return Result.success(checkInService.saveDailyContent(dto));
    }

    @DeleteMapping("/daily-content/{id}")
    @Operation(summary = "删除打卡清单单条记录", description = "按ID删除打卡清单中的单条内容记录")
    public Result<CheckInDailyContentVO> deleteDailyContent(@PathVariable Long id,
                                                            @Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.deleteDailyContent(id, userId));
    }

    @GetMapping("/week")
    @Operation(summary = "本周打卡概览", description = "返回本周每一天的打卡状态、心情和总分")
    public Result<CheckInWeekVO> week(@Parameter(description = "用户ID") @RequestParam Long userId,
                                      @Parameter(description = "周内任意一天，不传默认今天") @RequestParam(required = false) String date) {
        CheckInWeekQueryDTO dto = new CheckInWeekQueryDTO();
        dto.setUserId(userId);
        dto.setDate(date == null || date.isBlank() ? null : java.time.LocalDate.parse(date));
        return Result.success(checkInService.getWeekOverview(dto));
    }

    @GetMapping("/month")
    @Operation(summary = "月历打卡详情", description = "查询某个月每天的打卡状态、心情和月累计完成天数")
    public Result<CheckInMonthVO> month(@Parameter(description = "用户ID") @RequestParam Long userId,
                                       @Parameter(description = "月份内任意一天，不传默认今天") @RequestParam(required = false) String month) {
        CheckInMonthQueryDTO dto = new CheckInMonthQueryDTO();
        dto.setUserId(userId);
        dto.setMonth(month == null || month.isBlank() ? null : java.time.LocalDate.parse(month));
        return Result.success(checkInService.getMonthOverview(dto));
    }

    @GetMapping("/milestones")
    @Operation(summary = "连续打卡里程碑", description = "查询连续打卡里程碑的进度和解锁状态")
    public Result<CheckInMilestoneVO> milestones(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.getMilestoneOverview(userId));
    }

    @PostMapping("/milestones/refresh")
    @Operation(summary = "刷新里程碑进度", description = "如果今天完成打卡则刷新里程碑进度")
    public Result<CheckInMilestoneVO> refreshMilestones(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(checkInService.refreshMilestoneProgress(userId));
    }
}
