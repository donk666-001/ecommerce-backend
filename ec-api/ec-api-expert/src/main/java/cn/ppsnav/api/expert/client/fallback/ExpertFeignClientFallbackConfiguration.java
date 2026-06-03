package cn.ppsnav.api.expert.client.fallback;

import org.springframework.context.annotation.Bean;

public class ExpertFeignClientFallbackConfiguration {

    @Bean
    public ExpertFeignClientFallbackFactory expertFeignClientFallbackFactory() {
        return new ExpertFeignClientFallbackFactory();
    }
}
