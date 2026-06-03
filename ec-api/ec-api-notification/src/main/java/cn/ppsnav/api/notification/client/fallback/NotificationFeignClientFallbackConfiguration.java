package cn.ppsnav.api.notification.client.fallback;

import org.springframework.context.annotation.Bean;

public class NotificationFeignClientFallbackConfiguration {

    @Bean
    public NotificationFeignClientFallbackFactory notificationFeignClientFallbackFactory() {
        return new NotificationFeignClientFallbackFactory();
    }
}
