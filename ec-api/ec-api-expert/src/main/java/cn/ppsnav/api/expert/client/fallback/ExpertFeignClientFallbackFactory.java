package cn.ppsnav.api.expert.client.fallback;

import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.List;

public class ExpertFeignClientFallbackFactory implements FallbackFactory<ExpertFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(ExpertFeignClientFallbackFactory.class);

    @Override
    public ExpertFeignClient create(Throwable cause) {
        return new ExpertFeignClient() {
            @Override
            public Result<List<ExpertCardDTO>> getRecommendExperts(int limit) {
                log.warn("[SentinelFallback] ec-expert recommend unavailable, limit={}", limit, cause);
                return Result.success(List.of());
            }

            @Override
            public Result<ExpertBasicDTO> getExpertById(Long expertId) {
                log.warn("[SentinelFallback] ec-expert detail unavailable, expertId={}", expertId, cause);
                return Result.failed(503, "专家服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<ExpertBasicDTO> getExpertByUserId(Long userId) {
                log.warn("[SentinelFallback] ec-expert by-user unavailable, userId={}", userId, cause);
                return Result.failed(503, "专家服务暂时不可用，请稍后重试");
            }
            @Override
            public Result<List<Long>> getExpertIdsByUserId(Long userId) {
                log.warn("[SentinelFallback] ec-expert ids by-user unavailable, userId={}", userId, cause);
                return Result.success(List.of());
            }
        };
    }
}
