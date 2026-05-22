package cn.ppsnav.gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    @Value("${jwt.secret}")
    private String secret;

    private static final List<String> WHITE_LIST = List.of(
            "/auth/login",
            "/users/register"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        log.debug("=== Gateway Filter: path={}, method={} ===", path, exchange.getRequest().getMethod());

        // 内部接口禁止从网关访问
        if (path.startsWith("/internal/")) {
            log.warn("Blocked internal access: {}", path);
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }

        // 白名单直接放行
        if (WHITE_LIST.stream().anyMatch(path::startsWith)) {
            log.debug("White list matched, bypassing auth for: {}", path);
            return chain.filter(exchange);
        }

        // 校验 JWT - 优先从 Authorization Header 读取，其次从 Cookie 读取
        String token = extractToken(exchange);
        if (token == null || token.isEmpty()) {
            log.debug("Missing JWT token for path: {}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String userId = claims.getSubject();
            String role = claims.get("role", String.class);
            log.debug("Authenticated userId={} role={} path={}", userId, role, path);

            ServerWebExchange mutated = exchange.mutate()
                    .request(r -> r.header("X-User-Id", userId).header("X-User-Role", role))
                    .build();
            return chain.filter(mutated);

        } catch (JwtException e) {
            log.debug("JWT validation failed: {}", e.getMessage());
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * 从请求中提取 JWT Token
     * 优先从 Authorization Header 读取，其次从 Cookie 读取
     */
    private String extractToken(ServerWebExchange exchange) {
        // 1. 尝试从 Authorization Header 读取
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // 2. 尝试从 Cookie 读取（access_token 或 accessToken）
        List<String> cookies = exchange.getRequest().getHeaders().get(HttpHeaders.COOKIE);
        if (cookies != null) {
            for (String cookie : cookies) {
                String[] pairs = cookie.split(";");
                for (String pair : pairs) {
                    String[] keyValue = pair.trim().split("=", 2);
                    if (keyValue.length == 2) {
                        String name = keyValue[0].trim();
                        String value = keyValue[1].trim();
                        // 常见的 access token cookie 名称
                        if ("access_token".equals(name) || "accessToken".equals(name) || "jwt".equals(name)) {
                            return value;
                        }
                    }
                }
            }
        }

        return null;
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
