package cn.ppsnav.content.controller;

import cn.ppsnav.api.content.dto.*;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.service.InternalContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内容服务内部接口（仅供服务间 Feign 调用，不经过 Gateway 对外暴露）
 */
@Slf4j
@RestController
@RequestMapping("/internal/content")
@RequiredArgsConstructor
@Tag(name = "内部内容接口", description = "供 ec-ai 通过 Feign 调用，禁止对外暴露")
public class InternalContentController {

    private final InternalContentService internalContentService;

    /**
     * 获取用户画像摘要（体质、节气、经期阶段、睡眠类型）
     */
    @GetMapping("/profiles/{userId}")
    @Operation(summary = "获取用户画像摘要", description = "返回体质、节气、经期阶段、睡眠类型及使用的数据维度；不返回完整经期明细")
    public Result<UserProfileDTO> getUserProfile(
            @PathVariable @Parameter(description = "用户ID") Long userId) {
        log.debug("[内部内容] 获取用户画像, userId={}", userId);
        return Result.success(internalContentService.getUserProfile(userId));
    }

    /**
     * 获取最近 7/30 天睡眠汇总
     */
    @GetMapping("/sleep-summary")
    @Operation(summary = "获取睡眠摘要", description = "聚合最近 7/30 天睡眠数据；数据不足时返回稳定结构不抛异常")
    public Result<SleepSummaryDTO> getSleepSummary(
            @RequestParam @Parameter(description = "用户ID") Long userId,
            @RequestParam @Parameter(description = "查询天数，只允许 7 或 30") Integer days) {
        log.debug("[内部内容] 获取睡眠摘要, userId={}, days={}", userId, days);
        return Result.success(internalContentService.getSleepSummary(userId, days));
    }

    /**
     * 关系型养生知识检索
     */
    @PostMapping("/wellness/search")
    @Operation(summary = "养生知识检索", description = "从关系型表检索节气养生内容和食疗方；limit 最大 5")
    public Result<List<WellnessKnowledgeDTO>> searchWellnessKnowledge(
            @RequestBody WellnessKnowledgeQueryDTO request) {
        log.debug("[内部内容] 知识检索, query={}, tags={}", request.getQuery(), request.getTags());
        return Result.success(internalContentService.searchWellnessKnowledge(request));
    }

}
