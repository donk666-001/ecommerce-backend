package cn.ppsnav.api.content.client.fallback;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeQueryDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.List;

public class ContentFeignClientFallbackFactory implements FallbackFactory<ContentFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(ContentFeignClientFallbackFactory.class);

    @Override
    public ContentFeignClient create(Throwable cause) {
        return new ContentFeignClient() {
            @Override
            public Result<UserProfileDTO> getUserProfile(Long userId) {
                log.warn("[SentinelFallback] ec-content profile unavailable, userId={}", userId, cause);
                return Result.failed(503, "内容画像服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<SleepSummaryDTO> getSleepSummary(Long userId, Integer days) {
                log.warn("[SentinelFallback] ec-content sleep summary unavailable, userId={}, days={}",
                        userId, days, cause);
                return Result.failed(503, "睡眠数据服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<List<WellnessKnowledgeDTO>> searchWellnessKnowledge(WellnessKnowledgeQueryDTO request) {
                log.warn("[SentinelFallback] ec-content wellness search unavailable", cause);
                return Result.success(List.of());
            }
        };
    }
}
