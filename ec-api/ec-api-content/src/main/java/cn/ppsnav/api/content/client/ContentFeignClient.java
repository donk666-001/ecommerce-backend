package cn.ppsnav.api.content.client;

import cn.ppsnav.api.content.client.fallback.ContentFeignClientFallbackConfiguration;
import cn.ppsnav.api.content.client.fallback.ContentFeignClientFallbackFactory;
import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeQueryDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内容服务内部 Feign 接口（供 ec-ai 调用，/internal/** 不对外暴露）
 */
@FeignClient(
        name = "ec-content",
        path = "/internal/content",
        fallbackFactory = ContentFeignClientFallbackFactory.class,
        configuration = ContentFeignClientFallbackConfiguration.class
)
public interface ContentFeignClient {

    /**
     * 获取用户画像摘要（体质、节气、经期阶段、睡眠类型）
     *
     * @param userId 目标用户ID（由调用方服务端上下文传入，不来自模型）
     */
    @GetMapping("/profiles/{userId}")
    Result<UserProfileDTO> getUserProfile(@PathVariable("userId") Long userId);

    /**
     * 获取用户最近 7/30 天睡眠汇总
     *
     * @param userId 目标用户ID
     * @param days   查询天数，只允许 7 或 30
     */
    @GetMapping("/sleep-summary")
    Result<SleepSummaryDTO> getSleepSummary(
            @RequestParam("userId") Long userId,
            @RequestParam("days") Integer days);

    /**
     * 关系型养生知识检索
     *
     * @param request 检索请求（关键词、标签、条数限制）
     */
    @PostMapping("/wellness/search")
    Result<List<WellnessKnowledgeDTO>> searchWellnessKnowledge(@RequestBody WellnessKnowledgeQueryDTO request);
}
