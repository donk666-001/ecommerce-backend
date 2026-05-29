package cn.ppsnav.notification.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.notification.model.vo.NotificationVO;
import cn.ppsnav.notification.service.NotificationService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户侧站内通知接口
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/notifications")
@Tag(name = "站内通知", description = "查询和维护当前登录用户的站内通知")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/my")
    @Operation(summary = "查询我的通知")
    public Result<Page<NotificationVO>> listMyNotifications(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(notificationService.listMyNotifications(userId, unreadOnly, page, size));
    }

    @PutMapping("/{notificationId}/read")
    @Operation(summary = "标记单条通知已读")
    public Result<Void> markRead(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long notificationId) {
        notificationService.markRead(userId, notificationId);
        return Result.success();
    }

    @PutMapping("/read-all")
    @Operation(summary = "标记全部通知已读")
    public Result<Void> markAllRead(@RequestHeader("X-User-Id") Long userId) {
        notificationService.markAllRead(userId);
        return Result.success();
    }
}
