package cn.ppsnav.notification.controller;

import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.notification.model.entity.Notification;
import cn.ppsnav.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 通知内部接口（仅供服务间 Feign 调用，网关不对外暴露 /internal/**）
 */
@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class NotificationInternalController {

    private final NotificationService notificationService;

    /**
     * 创建站内通知（入库 + WebSocket 推送，WebSocket 推送在后续实现阶段补充）
     */
    @PostMapping
    public Result<Map<String, Long>> createNotification(@RequestBody NotificationCreateDTO dto) {
        Notification notification = new Notification();
        notification.setUserId(dto.getUserId());
        notification.setType(dto.getType());
        notification.setTitle(dto.getTitle());
        notification.setBody(dto.getBody());
        notification.setPayload(dto.getPayload());
        notificationService.save(notification);
        return Result.success(Map.of("notificationId", notification.getId()));
    }
}
