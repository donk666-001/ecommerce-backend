package cn.ppsnav.api.notification.client;

import cn.ppsnav.api.notification.client.fallback.NotificationFeignClientFallbackConfiguration;
import cn.ppsnav.api.notification.client.fallback.NotificationFeignClientFallbackFactory;
import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * 通知服务内部 Feign 接口（供 ec-consult / ec-expert 调用）
 */
@FeignClient(
        name = "ec-notification",
        path = "/internal/notifications",
        fallbackFactory = NotificationFeignClientFallbackFactory.class,
        configuration = NotificationFeignClientFallbackConfiguration.class
)
public interface NotificationFeignClient {

    /**
     * 发站内通知，入库后同步推 WebSocket notification.new 事件
     */
    @PostMapping
    Result<Map<String, Long>> createNotification(@RequestBody NotificationCreateDTO dto);
}
