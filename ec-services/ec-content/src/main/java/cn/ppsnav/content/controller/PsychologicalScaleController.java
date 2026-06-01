package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.PsychologicalScaleTestSubmitDTO;
import cn.ppsnav.content.model.vo.PsychologicalScaleLatestVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleQuestionVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleTestResultVO;
import cn.ppsnav.content.service.PsychologicalScaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/psych-scale")
@RequiredArgsConstructor
@Tag(name = "养生智库-统一量表测评", description = "SAS、SDS、PSS、体质测试统一测评系统")
public class PsychologicalScaleController {

    private final PsychologicalScaleService psychologicalScaleService;

    @GetMapping("/{scaleCode}/questions")
    @Operation(summary = "获取量表题目", description = "根据量表编码获取对应题目和选项")
    public Result<List<PsychologicalScaleQuestionVO>> listQuestions(@PathVariable String scaleCode) {
        return Result.success(psychologicalScaleService.listQuestions(scaleCode));
    }

    @PostMapping("/{scaleCode}/test")
    @Operation(summary = "提交量表测试", description = "提交答案并返回测试结果，同时保存测试记录")
    public Result<PsychologicalScaleTestResultVO> submitTest(@PathVariable String scaleCode,
                                                             @RequestBody PsychologicalScaleTestSubmitDTO request) {
        return Result.success(psychologicalScaleService.submitTest(scaleCode, request));
    }

    @GetMapping("/{scaleCode}/latest")
    @Operation(summary = "查询最近一次测试", description = "根据用户ID和量表编码查询最近一次测试结果")
    public Result<PsychologicalScaleLatestVO> latest(@PathVariable String scaleCode,
                                                     @RequestParam("userId") Long userId) {
        return Result.success(psychologicalScaleService.getLatest(scaleCode, userId));
    }

    @GetMapping("/latest")
    @Operation(summary = "查询某用户最近一次测试", description = "不限定量表编码，返回该用户最近一次测试结果")
    public Result<PsychologicalScaleLatestVO> latestByUserId(@RequestParam("userId") Long userId) {
        return Result.success(psychologicalScaleService.getLatestByUserId(userId));
    }

    @GetMapping("/{scaleCode}/history")
    @Operation(summary = "查询测试历史", description = "根据用户ID和量表编码查询历史测试记录")
    public Result<List<PsychologicalScaleLatestVO>> history(@PathVariable String scaleCode,
                                                            @RequestParam("userId") Long userId) {
        return Result.success(psychologicalScaleService.getHistory(scaleCode, userId));
    }
}
