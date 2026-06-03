package cn.ppsnav.api.ai.client.fallback;

import org.springframework.context.annotation.Bean;

public class AiFeignClientFallbackConfiguration {

    @Bean
    public AiFeignClientFallbackFactory aiFeignClientFallbackFactory() {
        return new AiFeignClientFallbackFactory();
    }
}
