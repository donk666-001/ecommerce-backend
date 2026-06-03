package cn.ppsnav.api.consult.client;

import cn.ppsnav.api.consult.client.fallback.ConsultFeignClientFallbackConfiguration;
import cn.ppsnav.api.consult.client.fallback.ConsultFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Set;

/**
 * 咨询服务内部 Feign 接口（供 ec-expert 查询当前在线专家 ID 集合）
 */
@FeignClient(
        name = "ec-consult",
        path = "/internal/consult",
        fallbackFactory = ConsultFeignClientFallbackFactory.class,
        configuration = ConsultFeignClientFallbackConfiguration.class
)
public interface ConsultFeignClient {

    /**
     * 返回当前 STOMP 连接活跃的专家 ID 集合
     */
    @GetMapping("/online-experts")
    Set<Long> getOnlineExpertIds();
}
