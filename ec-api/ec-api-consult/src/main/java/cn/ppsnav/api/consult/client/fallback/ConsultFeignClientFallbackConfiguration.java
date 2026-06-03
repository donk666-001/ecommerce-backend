package cn.ppsnav.api.consult.client.fallback;

import org.springframework.context.annotation.Bean;

public class ConsultFeignClientFallbackConfiguration {

    @Bean
    public ConsultFeignClientFallbackFactory consultFeignClientFallbackFactory() {
        return new ConsultFeignClientFallbackFactory();
    }
}
