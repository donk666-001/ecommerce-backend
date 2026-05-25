package cn.ppsnav.circle.controller;

import cn.ppsnav.circle.model.vo.ExpertCardVO;
import cn.ppsnav.circle.service.CircleService;
import cn.ppsnav.common.core.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 圈内首页控制器
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/circle")
@Tag(name = "圈内首页", description = "推荐专家接口（供在线咨询 tab 消费）")
public class CircleController {

    private final CircleService circleService;

    @GetMapping("/experts/recommend")
    @Operation(
            summary = "推荐专家列表",
            description = "返回已审核专家，按评分/咨询量降序。供在线咨询 tab 顶部专家卡片网格使用"
    )
    public Result<Map<String, List<ExpertCardVO>>> getRecommendExperts(
            @Parameter(description = "返回数量，默认 6，最大 20", example = "6")
            @RequestParam(defaultValue = "6") int limit) {
        List<ExpertCardVO> items = circleService.getRecommendExperts(limit);
        return Result.success(Map.of("items", items));
    }
}
