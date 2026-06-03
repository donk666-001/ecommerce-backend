package cn.ppsnav.api.expert.client;

import cn.ppsnav.api.expert.client.fallback.ExpertFeignClientFallbackConfiguration;
import cn.ppsnav.api.expert.client.fallback.ExpertFeignClientFallbackFactory;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 专家服务内部 Feign 接口（供 ec-circle / ec-consult 调用）
 */
@FeignClient(
        name = "ec-expert",
        path = "/internal/experts",
        fallbackFactory = ExpertFeignClientFallbackFactory.class,
        configuration = ExpertFeignClientFallbackConfiguration.class
)
public interface ExpertFeignClient {

    /**
     * 获取推荐专家列表（按评分降序）
     */
    @GetMapping("/recommend")
    Result<List<ExpertCardDTO>> getRecommendExperts(@RequestParam("limit") int limit);

    /**
     * 获取单个专家基础信息
     */
    @GetMapping("/{expertId}")
    Result<ExpertBasicDTO> getExpertById(@PathVariable("expertId") Long expertId);

    /**
     * 根据 userId 查询专家信息（供 ec-consult 校验专家身份）
     */
    @GetMapping("/by-user/{userId}")
    Result<ExpertBasicDTO> getExpertByUserId(@PathVariable("userId") Long userId);

    /**
     * 根据 userId 查询当前专家账号可处理的 expertId 集合。
     */
    @GetMapping("/by-user/{userId}/ids")
    Result<List<Long>> getExpertIdsByUserId(@PathVariable("userId") Long userId);
}
