package cn.ppsnav.product.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * 商品客服 STOMP over WebSocket 配置
 * 鉴权流程：网关 AuthInfoGlobalFilter 注入 X-User-Id → HandshakeInterceptor 存入 sessionAttributes
 * → StompChannelInterceptor.CONNECT 读取并设置 Principal
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class ProductCsWebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final ProductCsStompChannelInterceptor productCsStompChannelInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/product-cs")
                .setAllowedOriginPatterns("*")
                .addInterceptors(new HandshakeInterceptor() {
                    @Override
                    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                            WebSocketHandler wsHandler, Map<String, Object> attributes) {
                        // 网关 AuthInfoGlobalFilter 已将 userId 写入请求头
                        String userId = request.getHeaders().getFirst("X-User-Id");
                        if (userId != null) {
                            attributes.put("userId", userId);
                        }
                        return true;
                    }

                    @Override
                    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                            WebSocketHandler wsHandler, Exception exception) {
                    }
                });
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(productCsStompChannelInterceptor);
    }
}
