package cn.ppsnav.expert.controller;

import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.service.ExpertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 专家内部接口（仅供 ec-circle / ec-consult 通过 Feign 调用，网关不对外暴露）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/experts")
@Tag(name = "名医健康圈-专家内部接口", description = "仅供服务间 Feign 调用")
public class ExpertInternalController {

    private final ExpertService expertService;

    @GetMapping("/recommend")
    @Operation(summary = "获取推荐专家列表", description = "按评分/咨询量降序返回已审核专家，供 ec-circle 推荐接口使用")
    public Result<List<ExpertCardDTO>> getRecommendExperts(
            @Parameter(description = "返回数量，最大 20", example = "6")
            @RequestParam(defaultValue = "6") int limit) {
        return Result.success(expertService.getRecommendExperts(limit));
    }

    @GetMapping("/{expertId}")
    @Operation(summary = "按 ID 查询专家基础信息", description = "供 ec-consult 创建/校验会话时调用")
    public Result<ExpertBasicDTO> getExpertById(
            @Parameter(description = "专家 ID", example = "1")
            @PathVariable Long expertId) {
        ExpertBasicDTO dto = expertService.getExpertById(expertId);
        if (dto == null) return Result.failed(404, "专家不存在");
        return Result.success(dto);
    }

    @GetMapping("/by-user/{userId}")
    @Operation(summary = "按 userId 查询专家", description = "供 ec-consult 校验请求者专家身份，无专家记录返回 404")
    public Result<ExpertBasicDTO> getExpertByUserId(
            @Parameter(description = "用户 ID", example = "1")
            @PathVariable Long userId) {
        ExpertBasicDTO dto = expertService.getExpertByUserId(userId);
        if (dto == null) return Result.failed(404, "该用户无专家记录");
        return Result.success(dto);
    }
    @GetMapping("/by-user/{userId}/ids")
    @Operation(summary = "按 userId 查询可处理专家 ID", description = "供 ec-consult 查询专家账号可处理的历史/当前 expertId")
    public Result<List<Long>> getExpertIdsByUserId(
            @Parameter(description = "用户 ID", example = "1")
            @PathVariable Long userId) {
        List<Long> ids = expertService.getExpertIdsByUserId(userId);
        if (ids == null || ids.isEmpty()) return Result.failed(404, "该用户无专家记录");
        return Result.success(ids);
    }
}
