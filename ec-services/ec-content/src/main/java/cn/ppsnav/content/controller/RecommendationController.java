package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.RecommendationCardVO;
import cn.ppsnav.content.model.vo.RecommendationHomeVO;
import cn.ppsnav.content.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/recommendation")
@RequiredArgsConstructor
@Tag(name = "养生智库-个性推荐", description = "统一推荐入口，支持首页精选和分类推荐")
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/home")
    @Operation(summary = "首页今日为你精选", description = "根据用户画像返回首页推荐卡片列表")
    public Result<RecommendationHomeVO> home(@RequestParam Long userId) {
        return Result.success(recommendationService.getHomeRecommendations(userId));
    }

    @GetMapping("/category/{category}")
    @Operation(summary = "按分类获取推荐", description = "根据分类获取推荐卡片列表")
    public Result<List<RecommendationCardVO>> byCategory(@PathVariable String category,
                                                         @Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(recommendationService.listRecommendationsByCategory(category, userId));
    }
}
