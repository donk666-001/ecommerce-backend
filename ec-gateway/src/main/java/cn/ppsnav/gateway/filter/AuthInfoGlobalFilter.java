package cn.ppsnav.gateway.filter;

import cn.ppsnav.common.core.util.JWT;
import cn.ppsnav.gateway.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Set;

/**
 * 认证信息全局过滤器
 * 从 Cookie 中提取 Token，解析用户信息并添加到请求头传递给下游服务
 */
@Slf4j
@Component
public class AuthInfoGlobalFilter implements GlobalFilter, Ordered {

    private final JWT jwt;
    private final JwtUtil jwtUtil;

    // 过滤器特定的白名单（不需要传递用户信息的接口）
    private static final Set<String> FILTER_WHITE_LIST = Set.of(
            "/users/base"
    );

    public AuthInfoGlobalFilter(JWT jwt, JwtUtil jwtUtil) {
        this.jwt = jwt;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // 白名单接口不需要解析 Token
        if (jwtUtil.isCommonWhiteListPath(path) || FILTER_WHITE_LIST.contains(path)) {
            return chain.filter(exchange);
        }

        // 使用 JwtUtil 验证并解析 Token
        JwtUtil.TokenInfo tokenInfo = JwtUtil.validateAndParseFromExchange(jwt, exchange);

        if (tokenInfo == null) {
            log.debug("未找到有效 Token，路径: {}", path);
            return chain.filter(exchange);
        }

        log.debug("解析 Token 成功，用户ID: {}, 权限: {}, 路径: {}",
                tokenInfo.userId(), tokenInfo.privileges(), path);

        // 将用户信息添加到请求头，传递给下游微服务
        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", tokenInfo.userId())
                .header("X-User-Privileges", tokenInfo.privileges())
                .build();

        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(mutatedRequest)
                .build();

        return chain.filter(mutatedExchange);
    }

    @Override
    public int getOrder() {
        // 确保在路由过滤器之前执行
        return -100;
    }
}
