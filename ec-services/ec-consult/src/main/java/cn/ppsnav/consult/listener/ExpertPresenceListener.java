package cn.ppsnav.consult.listener;

import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.consult.model.vo.StompMessageFrame;
import cn.ppsnav.consult.service.ExpertPresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * STOMP 会话生命周期监听器：专家连接时标记在线，断连时标记离线，并广播状态变更。
 * 通过 userId→expertId 缓存消除断连路径的 Feign 阻塞调用，引用计数 Service 支持多 Tab。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpertPresenceListener {

    private static final String BROADCAST_TOPIC = "/topic/expert.online.status";

    private final ExpertPresenceService expertPresenceService;
    private final ExpertFeignClient expertFeignClient;
    private final SimpMessagingTemplate messagingTemplate;

    /** userId → expertId 缓存，避免 connect/disconnect 重复 Feign 调用 */
    private final ConcurrentHashMap<Long, Long> userExpertCache = new ConcurrentHashMap<>();

    @EventListener
    public void onConnect(SessionConnectEvent event) {
        try {
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
            Principal user = accessor.getUser();
            if (user == null) {
                log.debug("[Presence] CONNECT 无 Principal（未登录），跳过");
                return;
            }
            Long userId = Long.parseLong(user.getName());

            Long expertId = userExpertCache.computeIfAbsent(userId, uid -> {
                try {
                    ExpertBasicDTO expert = expertFeignClient.getExpertByUserId(uid).getData();
                    return expert != null ? expert.getId() : null;
                } catch (Exception e) {
                    log.warn("[Presence] Feign 查询专家信息失败 userId={}: {}", uid, e.getMessage());
                    return null;
                }
            });

            if (expertId == null) {
                log.debug("[Presence] userId={} 无专家记录，跳过标记上线", userId);
                return;
            }

            if (expertPresenceService.markOnline(expertId)) {
                broadcast(expertId, true);
            }
            log.info("[Presence] 专家上线 expertId={} userId={}", expertId, userId);
        } catch (Exception e) {
            log.warn("[Presence] CONNECT 处理异常，跳过标记上线: {}", e.getMessage());
        }
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        try {
            Principal user = event.getUser();
            if (user == null) {
                log.debug("[Presence] DISCONNECT 无 Principal，跳过");
                return;
            }
            Long userId = Long.parseLong(user.getName());

            // 从缓存取 expertId（不复用 Feign，避免阻塞事件线程和远端不可达丢广播）
            Long expertId = userExpertCache.get(userId);
            if (expertId == null) {
                log.debug("[Presence] userId={} 缓存未命中，跳过标记下线", userId);
                return;
            }

            if (expertPresenceService.markOffline(expertId)) {
                broadcast(expertId, false);
            }
            log.info("[Presence] 专家下线 expertId={} userId={}", expertId, userId);
        } catch (Exception e) {
            log.warn("[Presence] DISCONNECT 处理异常，跳过标记下线: {}", e.getMessage());
        }
    }

    private void broadcast(Long expertId, boolean online) {
        StompMessageFrame frame = new StompMessageFrame(
                "expert.online.status",
                null,
                Map.of("expertId", expertId, "online", online),
                LocalDateTime.now().toString()
        );
        messagingTemplate.convertAndSend(BROADCAST_TOPIC, frame);
    }
}
