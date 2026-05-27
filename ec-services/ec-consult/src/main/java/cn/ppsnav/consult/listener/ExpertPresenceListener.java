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

/**
 * STOMP 会话生命周期监听器：专家连接时标记在线，断连时标记离线，并广播状态变更。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpertPresenceListener {

    private static final String BROADCAST_TOPIC = "/topic/expert.online.status";

    private final ExpertPresenceService expertPresenceService;
    private final ExpertFeignClient expertFeignClient;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * STOMP CONNECT 帧处理完成后触发。
     * Principal 已由 StompChannelInterceptor 设置到消息头。
     */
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
            ExpertBasicDTO expert = expertFeignClient.getExpertByUserId(userId).getData();
            if (expert == null) {
                log.debug("[Presence] userId={} 无专家记录，跳过标记上线", userId);
                return;
            }
            expertPresenceService.markOnline(expert.getId());
            broadcast(expert.getId(), true);
            log.info("[Presence] 专家上线 expertId={} userId={}", expert.getId(), userId);
        } catch (Exception e) {
            log.warn("[Presence] CONNECT 处理异常，跳过标记上线: {}", e.getMessage());
        }
    }

    /**
     * STOMP 连接断开时触发（TCP 断开或 DISCONNECT 帧均会触发）。
     */
    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        try {
            Principal user = event.getUser();
            if (user == null) {
                log.debug("[Presence] DISCONNECT 无 Principal，跳过");
                return;
            }
            Long userId = Long.parseLong(user.getName());
            ExpertBasicDTO expert = expertFeignClient.getExpertByUserId(userId).getData();
            if (expert == null) {
                log.debug("[Presence] userId={} 无专家记录，跳过标记下线", userId);
                return;
            }
            expertPresenceService.markOffline(expert.getId());
            broadcast(expert.getId(), false);
            log.info("[Presence] 专家下线 expertId={} userId={}", expert.getId(), userId);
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
