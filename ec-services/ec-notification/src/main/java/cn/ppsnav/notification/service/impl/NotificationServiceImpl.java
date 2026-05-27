package cn.ppsnav.notification.service.impl;

import cn.ppsnav.notification.mapper.NotificationMapper;
import cn.ppsnav.notification.model.entity.Notification;
import cn.ppsnav.notification.service.NotificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 站内通知 Service 实现
 */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {
}
