package cn.ppsnav.notification.service;

import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.notification.model.entity.Notification;
import cn.ppsnav.notification.model.vo.NotificationVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 站内通知 Service 接口
 */
public interface NotificationService extends IService<Notification> {

    /** 创建通知并实时推送给接收用户 */
    Notification createNotification(NotificationCreateDTO dto);

    /** 查询当前用户通知列表 */
    Page<NotificationVO> listMyNotifications(Long userId, boolean unreadOnly, int page, int size);

    /** 标记单条通知已读 */
    void markRead(Long userId, Long notificationId);

    /** 标记当前用户所有通知已读 */
    void markAllRead(Long userId);
}
