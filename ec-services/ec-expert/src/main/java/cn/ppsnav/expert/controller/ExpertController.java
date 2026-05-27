package cn.ppsnav.expert.controller;

import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.service.ExpertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 专家公开接口（供前端直接调用） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/experts")
@Tag(name = "专家公开接口", description = "前端直接调用的专家接口")
public class ExpertController {

    private final ExpertService expertService;

    @GetMapping("/recommend")
    @Operation(summary = "推荐专家列表", description = "返回已审核专家，默认取 12 条，按入驻时间降序")
    public Result<List<ExpertCardDTO>> getRecommendExperts(
            @Parameter(description = "返回数量，默认 12，最大 20", example = "12")
            @RequestParam(defaultValue = "12") int limit) {
        return Result.success(expertService.getRecommendExperts(limit));
    }
}
