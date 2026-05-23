package cn.ppsnav.gateway.config;

import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.starter.entity.security.JWT;
import cn.ppsnav.starter.entity.security.cookie.E_Cookie;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
public class JwtAuthenticationConverter implements ServerAuthenticationConverter {

    private final JWT jwt;
    private final ObjectMapper objectMapper = new ObjectMapper(); // 直接创建实例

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

        // 双令牌解析机制
        // 检查访问令牌
        String accessToken = getAccessToken(exchange);
        if (Objects.isNull(accessToken)) {
            log.debug("[{}]访问令牌不存在，查看刷新令牌是否有效……", path);
            String refreshToken = getRefreshToken(exchange);
            if (Objects.nonNull(refreshToken)) {
                // 仅检查是否过期
                if (jwt.hasValid(refreshToken)) {
                    // 若当前接口就是 /users/refresh，则返回访问令牌
                    if (path.startsWith("/users/refresh")) {
                        log.info("刷新令牌的用户ID：{}", jwt.getUserIdFromToken(refreshToken));
                        return Mono.just(new UsernamePasswordAuthenticationToken(jwt.getUserIdFromToken(refreshToken), null));
                    }
                    // 否则提示前端调用刷新令牌接口
                    log.debug("[{}]刷新令牌有效，请调用刷新令牌接口", path);
                    return writeErrorResponse(exchange, HttpStatus.FORBIDDEN, "刷新令牌有效，请调用刷新令牌接口");
                } else {
                    log.debug("[{}]刷新令牌已过期，请重新登录", path);
                    return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "刷新令牌已过期，请重新登录");
                }
            } else {
                log.info("[{}]刷新令牌不存在，请重新登录", path);
                return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "刷新令牌不存在，请重新登录");
            }
        } else {
            log.debug("[{}]访问令牌有效，开始解析 Token……", path);
            if (!jwt.hasValid(accessToken)) {
                log.debug("JWT 令牌无效或已过期，路径为......: {}", path);
                return Mono.empty();
            }

            try {
                Claims claims = jwt.parseToken(accessToken);
                String userId = claims.getSubject();
                String privileges = claims.get("privileges", String.class);
                log.debug("解析 Token 成功，用户ID: {}, 权限: {}", userId, privileges);

                // 将权限字符串转换为 Spring Security 的 GrantedAuthority 列表
                List<SimpleGrantedAuthority> authorities = Arrays.stream(privileges.split(",")).map(p -> new SimpleGrantedAuthority(p.trim())).collect(Collectors.toList());
                log.debug("权限列表: {}", authorities);

                // 构造 Authentication 对象 (Principal, Credentials, Authorities)
                Authentication auth = new UsernamePasswordAuthenticationToken(userId, null, authorities);

                // 返回认证对象，Spring Security 会处理后续流程
                return Mono.just(auth);
            } catch (Exception e) {
                log.debug("JWT 解析失败: {}", e.getMessage());
                return Mono.empty();
            }
        }
    }

    /**
     * 直接操作 Response 对象，写入状态码和 JSON
     * 绕过 Security 的独断异常捕获的响应机制
     */
    private Mono<@NotNull Authentication> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();

        // 1. 设置响应状态码
        response.setStatusCode(status);
        // 2. 设置响应类型为 JSON
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        try {
            // 3. 将对象转为字节数组写入 Response
            byte[] bytes = objectMapper.writeValueAsBytes(Response.paramError(message).setCode(status.value()));
            DataBuffer buffer = response.bufferFactory().wrap(bytes);

            // 4. 写入响应体。使用 then() 确保写入完成后再执行 setComplete
            return response.writeWith(Mono.just(buffer))
                    .then(Mono.empty()); // 最终返回 Mono.empty()，满足方法签名的返回值要求
        } catch (JsonProcessingException e) {
            log.error("构建错误响应 JSON 失败", e);
            // 极端情况 JSON 转换失败，也要把响应结束掉
            return response.setComplete().then(Mono.empty());
        }
    }


    /**
     * 判断是否为白名单路径
     */
    private boolean isWhiteListPath(String path) {
        return "/auth/login".equals(path)
                || "/users/login".equals(path)
                || "/users/register".equals(path);
    }

    /**
     * 提取访问令牌
     */
    private String getAccessToken(ServerWebExchange exchange) {
        List<String> targetCookieNames = List.of(E_Cookie.ACCESS.toString());
        for (String name : targetCookieNames) {
            HttpCookie cookie = exchange.getRequest().getCookies().getFirst(name);
            if (cookie != null) {
                return cookie.getValue();
            }
        }
        return null;
    }

    /**
     * 提取刷新令牌
     */
    private String getRefreshToken(ServerWebExchange exchange) {
        List<String> targetCookieNames = List.of(E_Cookie.REFRESH.toString());
        for (String name : targetCookieNames) {
            HttpCookie cookie = exchange.getRequest().getCookies().getFirst(name);
            if (cookie != null) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
