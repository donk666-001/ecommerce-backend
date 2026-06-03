package cn.ppsnav.gateway.config;

import cn.ppsnav.common.core.util.JWT;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.gateway.util.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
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
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JwtUtil jwtUtil;
    private final ReactiveStringRedisTemplate redisTemplate;

    public JwtAuthenticationConverter(JWT jwt, JwtUtil jwtUtil, ReactiveStringRedisTemplate redisTemplate) {
        this.jwt = jwt;
        this.jwtUtil = jwtUtil;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public @NotNull Mono<@NotNull Authentication> convert(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        log.info("JwtAuthenticationConverter 处理请求路径: {}", path);

        // 1. 白名单接口直接跳过认证
        if (jwtUtil.isCommonWhiteListPath(path)) {
            log.info("白名单接口，跳过认证: {}", path);
            return Mono.empty();
        }

        // 2. 内部接口直接返回空 Mono，后续 Security 的 denyAll 会拦截
//        if (path.startsWith("/internal/")) {
//            log.info("内部接口，跳过认证: {}", path);
//            return Mono.empty();
//        }

        // 双令牌解析机制
        String accessToken = JwtUtil.getAccessToken(exchange);
        if (Objects.isNull(accessToken)) {
            log.info("[{}]访问令牌不存在，查看刷新令牌是否有效……", path);
            return handleMissingAccessToken(exchange, path);
        }

        return validateAccessToken(exchange, accessToken, path);
    }

    /**
     * 处理访问令牌不存在的情况
     */
    private Mono<Authentication> handleMissingAccessToken(ServerWebExchange exchange, String path) {
        String refreshToken = JwtUtil.getRefreshToken(exchange);

        if (Objects.isNull(refreshToken)) {
            log.info("[{}]刷新令牌不存在，请重新登录", path);
            return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "刷新令牌不存在，请重新登录");
        }

        // 检查刷新令牌黑名单
        return redisTemplate.hasKey("blacklist:refresh:" + refreshToken)
                .flatMap(isBlacklisted -> {
                    if (Boolean.TRUE.equals(isBlacklisted)) {
                        log.info("[{}]刷新令牌已在黑名单中", path);
                        return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "刷新令牌已失效，请重新登录");
                    }

                    if (!jwt.hasValid(refreshToken)) {
                        log.info("[{}]刷新令牌已过期，请重新登录", path);
                        return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "刷新令牌已过期，请重新登录");
                    }

                    // 刷新令牌有效，允许访问刷新接口和登出接口
                    String userIdStr = jwt.getUserIdFromToken(refreshToken);
                    if (path.startsWith("/users/refresh") || path.startsWith("/users/logout")) {
                        log.info("[{}]刷新令牌有效，允许访问刷新/登出接口，用户ID：{}", path, userIdStr);
                        return Mono.just(new UsernamePasswordAuthenticationToken(userIdStr, null));
                    }

                    log.info("[{}]刷新令牌有效，但访问令牌缺失，请调用刷新令牌接口", path);
                    return writeErrorResponse(exchange, HttpStatus.FORBIDDEN, "访问令牌已失效，请刷新令牌");
                });
    }

    /**
     * 验证访问令牌并构建认证对象
     */
    private Mono<Authentication> validateAccessToken(ServerWebExchange exchange, String accessToken, String path) {
        log.info("[{}]访问令牌存在，开始解析 Token……", path);

        // 1. 检查 Redis 黑名单
        return redisTemplate.hasKey("blacklist:access:" + accessToken)
                .flatMap(isBlacklisted -> {
                    if (Boolean.TRUE.equals(isBlacklisted)) {
                        log.info("[{}]访问令牌已在黑名单中（已过期或被顶号）", path);
                        return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "访问令牌已失效，请刷新或重新登录");
                    }

                    // 2. 校验 JWT 格式与签名
                    JwtUtil.TokenInfo tokenInfo = JwtUtil.validateAndParseToken(jwt, accessToken);
                    if (tokenInfo == null) {
                        log.info("JWT 令牌无效或已过期，路径为......: {}", path);
                        return Mono.empty();
                    }

                    log.info("解析 Token 成功，用户ID: {}, 权限: {}", tokenInfo.userId(), tokenInfo.privileges());

                    List<SimpleGrantedAuthority> authorities = Arrays.stream(tokenInfo.privileges().split(","))
                            .map(p -> new SimpleGrantedAuthority(p.trim()))
                            .collect(Collectors.toList());
                    log.info("权限列表: {}", authorities);

                    Authentication auth = new UsernamePasswordAuthenticationToken(tokenInfo.userId(), null, authorities);
                    return Mono.just(auth);
                });
    }

    /**
     * 直接操作 Response 对象，写入状态码和 JSON
     */
    private Mono<@NotNull Authentication> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(Response.paramError(message).setCode(status.value()));
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer)).then(Mono.empty());
        } catch (JsonProcessingException e) {
            log.error("构建错误响应 JSON 失败", e);
            return response.setComplete().then(Mono.empty());
        }
    }
}
