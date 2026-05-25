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

/**
 * 专家内部接口（仅供 ec-circle / ec-consult 通过 Feign 调用，网关不对外暴露）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/experts")
@Tag(name = "专家内部接口", description = "仅供服务间 Feign 调用")
public class ExpertInternalController {

    private final ExpertService expertService;

    @GetMapping("/recommend")
    @Operation(summary = "获取推荐专家列表", description = "按评分/咨询量降序返回已审核专家，供 ec-circle 推荐接口使用")
    public Result<List<ExpertCardDTO>> getRecommendExperts(
            @Parameter(description = "返回数量，最大 20", example = "6")
            @RequestParam(defaultValue = "6") int limit) {
        return Result.success(expertService.getRecommendExperts(limit));
    }
}
