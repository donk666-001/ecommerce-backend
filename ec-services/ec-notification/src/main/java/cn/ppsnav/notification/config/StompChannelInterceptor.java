package cn.ppsnav.notification.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * STOMP 通道拦截器：在 CONNECT 帧时从 sessionAttributes 取 userId 并设置 Principal
 */
@Slf4j
@Component
public class StompChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
            String userId = sessionAttrs != null ? (String) sessionAttrs.get("userId") : null;
            if (userId != null) {
                accessor.setUser(new StompPrincipal(userId));
                log.debug("Notification STOMP CONNECT 认证成功 userId={}", userId);
            } else {
                log.warn("Notification STOMP CONNECT 无有效 userId（未登录或 Cookie 失效）");
            }
        }
        return message;
    }
}
