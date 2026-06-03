package cn.ppsnav.api.content.client.fallback;

import org.springframework.context.annotation.Bean;

public class ContentFeignClientFallbackConfiguration {

    @Bean
    public ContentFeignClientFallbackFactory contentFeignClientFallbackFactory() {
        return new ContentFeignClientFallbackFactory();
    }
}
