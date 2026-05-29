package cn.ppsnav.expert.controller;

import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.service.ExpertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 专家公开接口（经网关对外暴露，无需登录即可访问推荐列表）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/experts")
@Tag(name = "专家公开接口", description = "无需登录即可访问的专家信息接口")
public class ExpertController {

    private final ExpertService expertService;

    /**
     * 获取推荐专家列表（首页 / 圈内首页展示用，匿名可访问）
     */
    @GetMapping("/recommend")
    @Operation(summary = "推荐专家列表", description = "按综合评分降序返回已审核专家，圈内首页推荐区使用，无需登录")
    public Result<List<ExpertCardDTO>> getRecommendExperts(
            @Parameter(description = "返回数量，最大 20", example = "12")
            @RequestParam(defaultValue = "12") int limit) {
        return Result.success(expertService.getRecommendExperts(limit));
    }

    @GetMapping("/me")
    @Operation(summary = "当前专家信息", description = "根据当前登录用户查询 expert 主表信息")
    public Result<ExpertBasicDTO> getCurrentExpert(
            @RequestHeader("X-User-Id") Long userId) {
        ExpertBasicDTO dto = expertService.getExpertByUserId(userId);
        if (dto == null) return Result.failed(404, "当前用户无专家记录");
        return Result.success(dto);
    }
}
