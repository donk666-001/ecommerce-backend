package cn.ppsnav.notification.config;

import java.security.Principal;

/**
 * STOMP 连接用户身份（从网关注入的 X-User-Id 构建）
 */
public record StompPrincipal(String name) implements Principal {
    @Override
    public String getName() {
        return name;
    }
}
