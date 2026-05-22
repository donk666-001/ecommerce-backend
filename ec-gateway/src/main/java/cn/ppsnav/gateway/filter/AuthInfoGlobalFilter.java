package cn.ppsnav.gateway.filter;

import cn.ppsnav.starter.entity.security.JWT;
import cn.ppsnav.starter.entity.security.cookie.E_Cookie;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpCookie;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 认证信息全局过滤器
 * 从 Cookie 中提取 Token，解析用户信息并添加到请求头传递给下游服务
 */
@Slf4j
@Component
public class AuthInfoGlobalFilter implements GlobalFilter, Ordered {

    private final JWT jwt;

    public AuthInfoGlobalFilter(JWT jwt) {
        this.jwt = jwt;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // 白名单接口不需要解析 Token
        if (isWhiteListPath(path)) {
            return chain.filter(exchange);
        }

        // 从 Cookie 中提取 Token
        String token = extractToken(exchange);
        if (token == null) {
            log.debug("未找到 Token，路径: {}", path);
            return chain.filter(exchange);
        }

        // 解析 Token 并添加到请求头
        try {
            if (!jwt.hasValid(token)) {
                log.debug("JWT 令牌无效或已过期，路径: {}", path);
                return chain.filter(exchange);
            }

            Claims claims = jwt.parseToken(token);
            String userId = claims.getSubject();
            String privileges = claims.get("privileges", String.class);

            log.debug("解析 Token 成功，用户ID: {}, 权限: {}, 路径: {}", userId, privileges, path);

            // 将用户信息添加到请求头，传递给下游微服务
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-User-Id", userId)
                    .header("X-User-Privileges", privileges)
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(mutatedRequest)
                    .build();

            return chain.filter(mutatedExchange);

        } catch (Exception e) {
            log.debug("JWT 解析失败: {}", e.getMessage());
            return chain.filter(exchange);
        }
    }

    /**
     * 判断是否为白名单路径
     */
    private boolean isWhiteListPath(String path) {
        return "/auth/login".equals(path)
                || "/users/register".equals(path)
                || "/users/base".equals(path);
    }

    /**
     * 从 Cookie 中提取 Token
     */
    private String extractToken(ServerWebExchange exchange) {
        List<String> targetCookieNames = List.of(E_Cookie.ACCESS.toString(), E_Cookie.REFRESH.toString());
        for (String name : targetCookieNames) {
            HttpCookie cookie = exchange.getRequest().getCookies().getFirst(name);
            if (cookie != null) {
                return cookie.getValue();
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        // 确保在路由过滤器之前执行
        return -100;
    }
}
