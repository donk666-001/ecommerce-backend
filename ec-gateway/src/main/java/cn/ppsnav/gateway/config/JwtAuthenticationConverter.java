package cn.ppsnav.gateway.config;

import cn.ppsnav.starter.entity.security.JWT;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.http.HttpCookie;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class JwtAuthenticationConverter implements ServerAuthenticationConverter {

    private final JWT jwt;

    public JwtAuthenticationConverter(JWT jwt) {
        this.jwt = jwt;
    }

    @Override
    public @NotNull Mono<@NotNull Authentication> convert(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        log.debug("JwtAuthenticationConverter 处理请求路径: {}", path);

        // 1. 白名单接口直接跳过认证
        if (isWhiteListPath(path)) {
            log.debug("白名单接口，跳过认证: {}", path);
            return Mono.empty();
        }

        // 2. 内部接口直接返回空 Mono，后续 Security 的 denyAll 会拦截
        if (path.startsWith("/internal/")) {
            log.debug("内部接口，跳过认证: {}", path);
            return Mono.empty();
        }

        // 2. 提取 Token
        String token = extractToken(exchange);
        if (token == null) {
            log.debug("未找到 Token，路径: {}", path);
            return Mono.empty(); // 没有 Token，返回空，交给后续 Security 配置判断是 permitAll 还是 authenticated
        }

        // 3. 解析 Token
        try {
            if (!jwt.hasValid(token)) {
                log.debug("JWT token is invalid or expired for path: {}", path);
                return Mono.empty();
            }

            Claims claims = jwt.parseToken(token);
            String userId = claims.getSubject();
            String privileges = claims.get("privileges", String.class);

            // 将权限字符串转换为 Spring Security 的 GrantedAuthority 列表
            List<SimpleGrantedAuthority> authorities = Arrays.stream(privileges.split(",")).map(p -> new SimpleGrantedAuthority("ROLE_" + p.trim())).collect(Collectors.toList());

            // 构造 Authentication 对象 (Principal, Credentials, Authorities)
            Authentication auth = new UsernamePasswordAuthenticationToken(userId, null, authorities);

            // 【关键】将解析出的用户信息放入请求头，传递给下游微服务
            ServerHttpRequest mutatedRequest = request.mutate().header("X-User-Id", userId).header("X-User-Privileges", privileges).build();
            ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

            // 返回带有 Authentication 的 Mono，Security 会认为该请求已认证
            return Mono.just(auth);

        } catch (Exception e) {
            log.debug("JWT validation failed: {}", e.getMessage());
            return Mono.empty();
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
     * 安全提取 Token (WebFlux 原生方式)
     */
    private String extractToken(ServerWebExchange exchange) {
//        // 1. 从 Header 提取
//        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
//        if (authHeader != null && authHeader.startsWith("Bearer ")) {
//            return authHeader.substring(7);
//        }

        // 2. 从 Cookie 提取
        List<String> targetCookieNames = List.of("access_token", "accessToken", "jwt");
        for (String name : targetCookieNames) {
            HttpCookie cookie = exchange.getRequest().getCookies().getFirst(name);
            if (cookie != null) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
