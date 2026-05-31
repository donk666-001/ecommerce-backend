package cn.ppsnav.product.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * 商品客服 STOMP 通道拦截器
 * 在 CONNECT 阶段从 sessionAttributes 读取 userId，设置 Principal
 */
@Slf4j
@Component
public class ProductCsStompChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // 从 sessionAttributes 获取 userId（由 HandshakeInterceptor 设置）
            Object userId = accessor.getSessionAttributes() != null 
                    ? accessor.getSessionAttributes().get("userId") 
                    : null;

            if (userId != null) {
                // 设置 Principal，供 @MessageMapping 方法使用
                accessor.setUser(new ProductCsPrincipal(userId.toString()));
                log.debug("商品客服 WebSocket 连接建立，用户ID: {}", userId);
            } else {
                log.warn("商品客服 WebSocket 连接缺少用户ID");
            }
        }

        return message;
    }
}
