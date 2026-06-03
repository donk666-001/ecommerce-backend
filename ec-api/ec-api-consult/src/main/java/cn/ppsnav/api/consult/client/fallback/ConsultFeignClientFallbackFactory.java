package cn.ppsnav.api.consult.client.fallback;

import cn.ppsnav.api.consult.client.ConsultFeignClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Set;

public class ConsultFeignClientFallbackFactory implements FallbackFactory<ConsultFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(ConsultFeignClientFallbackFactory.class);

    @Override
    public ConsultFeignClient create(Throwable cause) {
        return new ConsultFeignClient() {
            @Override
            public Set<Long> getOnlineExpertIds() {
                log.warn("[SentinelFallback] ec-consult online expert ids unavailable", cause);
                return Set.of();
            }
        };
    }
}
