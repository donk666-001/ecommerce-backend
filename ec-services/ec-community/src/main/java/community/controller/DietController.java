package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.DietRecordSaveDTO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;
import community.service.DietService;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/diet")
@RequiredArgsConstructor
@Tag(name = "元气社区-饮食作息", description = "饮食记录、睡眠趋势与作息建议")
public class DietController {

    private final DietService dietService;

    @PostMapping("/record")
    @Operation(summary = "新增或修改饮食记录", description = "记录早餐/晚餐、饮食类型和卡路里")
    public Result<DietRecordVO> saveRecord(@RequestBody DietRecordSaveDTO dto) {
        return Result.success(dietService.saveDietRecord(dto));
    }

    @DeleteMapping("/record/{id}")
    @Operation(summary = "删除饮食记录", description = "按饮食记录ID直接删除自己的记录")
    public Result<DietRecordVO> deleteRecord(@Parameter(description = "饮食记录ID") @PathVariable Long id,
                                             @Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietService.deleteDietRecord(id, userId));
    }

    @GetMapping("/record/list")
    @Operation(summary = "查询某日饮食记录", description = "按用户和日期查询当天饮食记录")
    public Result<List<DietRecordVO>> listRecords(@Parameter(description = "用户ID") @RequestParam Long userId,
                                                  @Parameter(description = "日期") @RequestParam(required = false) String date) {
        LocalDate queryDate = date == null || date.isBlank() ? LocalDate.now() : LocalDate.parse(date);
        return Result.success(dietService.listDietRecords(userId, queryDate));
    }

    @GetMapping("/sleep-trend")
    @Operation(summary = "近7日睡眠趋势", description = "获取昨晚睡眠摘要和近7日睡眠时间趋势")
    public Result<DietSleepTrendVO> sleepTrend(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(dietService.getSleepTrend(userId));
    }
}
