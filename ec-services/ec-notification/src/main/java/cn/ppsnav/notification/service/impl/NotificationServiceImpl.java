package cn.ppsnav.notification.service.impl;

import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.notification.mapper.NotificationMapper;
import cn.ppsnav.notification.model.entity.Notification;
import cn.ppsnav.notification.model.vo.NotificationVO;
import cn.ppsnav.notification.service.NotificationService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 站内通知 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public Notification createNotification(NotificationCreateDTO dto) {
        Notification notification = new Notification();
        notification.setUserId(dto.getUserId());
        notification.setType(dto.getType());
        notification.setTitle(dto.getTitle());
        notification.setBody(dto.getBody());
        notification.setPayload(dto.getPayload());
        notification.setCreatedAt(LocalDateTime.now());
        save(notification);
        pushNotification(notification);
        return notification;
    }

    @Override
    public Page<NotificationVO> listMyNotifications(Long userId, boolean unreadOnly, int page, int size) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreatedAt);
        if (unreadOnly) {
            wrapper.eq(Notification::getIsRead, false);
        }

        Page<Notification> result = page(new Page<>(page, size), wrapper);
        Page<NotificationVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    public void markRead(Long userId, Long notificationId) {
        lambdaUpdate()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getId, notificationId)
                .set(Notification::getIsRead, true)
                .update();
    }

    @Override
    public void markAllRead(Long userId) {
        update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false)
                .set(Notification::getIsRead, true));
    }

    private void pushNotification(Notification notification) {
        try {
            Map<String, Object> frame = Map.of(
                    "event", "notification.new",
                    "data", toVO(notification));
            messagingTemplate.convertAndSend(
                    "/topic/notifications.user." + notification.getUserId(),
                    (Object) frame);
        } catch (Exception e) {
            log.warn("[Notification] WebSocket 推送失败 userId={}, notificationId={}: {}",
                    notification.getUserId(), notification.getId(), e.getMessage(), e);
        }
    }

    private NotificationVO toVO(Notification notification) {
        NotificationVO vo = new NotificationVO();
        vo.setId(notification.getId());
        vo.setType(notification.getType());
        vo.setTitle(notification.getTitle());
        vo.setBody(notification.getBody());
        vo.setPayload(notification.getPayload());
        vo.setIsRead(notification.getIsRead());
        vo.setCreatedAt(notification.getCreatedAt());
        return vo;
    }
}
