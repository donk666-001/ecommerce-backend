package cn.ppsnav.api.notification.client.fallback;

import cn.ppsnav.api.notification.client.NotificationFeignClient;
import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Map;

public class NotificationFeignClientFallbackFactory implements FallbackFactory<NotificationFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(NotificationFeignClientFallbackFactory.class);

    @Override
    public NotificationFeignClient create(Throwable cause) {
        return new NotificationFeignClient() {
            @Override
            public Result<Map<String, Long>> createNotification(NotificationCreateDTO dto) {
                Long userId = dto == null ? null : dto.getUserId();
                String type = dto == null ? null : dto.getType();
                log.warn("[SentinelFallback] ec-notification unavailable, userId={}, type={}", userId, type, cause);
                return Result.success(Map.of());
            }
        };
    }
}
