package cn.ppsnav.api.user.client.fallback;

import org.springframework.context.annotation.Bean;

public class UserFeignClientFallbackConfiguration {

    @Bean
    public UserFeignClientFallbackFactory userFeignClientFallbackFactory() {
        return new UserFeignClientFallbackFactory();
    }
}
