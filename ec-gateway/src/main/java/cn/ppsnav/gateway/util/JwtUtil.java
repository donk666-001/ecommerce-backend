package cn.ppsnav.gateway.util;

import cn.ppsnav.common.core.util.JWT;
import cn.ppsnav.common.core.util.cookie.E_Cookie;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpCookie;
import org.springframework.web.server.ServerWebExchange;

import java.util.Set;

/**
 * JWT 工具类
 * 统一处理 Token 提取、验证和解析
 */
@Slf4j
public class JwtUtil {

    // 公共白名单路径（无需任何认证凭证即可访问）
    private static final Set<String> COMMON_WHITE_LIST = Set.of(
            "/auth/login",
            "/users/login",
            "/users/register",
            "/circle/solar-term/current",
            "/sleep-records/apple-watch/import"
    );

    /**
     * 提取访问令牌
     */
    public static String getAccessToken(ServerWebExchange exchange) {
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(E_Cookie.ACCESS.toString());
        return cookie != null ? cookie.getValue() : null;
    }

    /**
     * 提取刷新令牌
     */
    public static String getRefreshToken(ServerWebExchange exchange) {
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(E_Cookie.REFRESH.toString());
        return cookie != null ? cookie.getValue() : null;
    }

    /**
     * 提取任意可用令牌（优先 Access，其次 Refresh）
     */
    public static String extractAnyToken(ServerWebExchange exchange) {
        String accessToken = getAccessToken(exchange);
        if (accessToken != null) {
            return accessToken;
        }
        return getRefreshToken(exchange);
    }

    /**
     * 判断是否为公共白名单路径
     */
    public static boolean isCommonWhiteListPath(String path) {
        return COMMON_WHITE_LIST.contains(path);
    }

    /**
     * Token 解析结果
     */
    public record TokenInfo(String userId, String privileges) {
    }

    /**
     * 验证并解析 Token
     *
     * @return TokenInfo 如果验证通过，否则返回 null
     */
    public static TokenInfo validateAndParseToken(JWT jwt, String token) {
        try {
            if (!jwt.hasValid(token)) {
                log.debug("JWT 令牌无效或已过期");
                return null;
            }

            Claims claims = jwt.parseToken(token);
            String userId = claims.getSubject();
            String privileges = claims.get("privileges", String.class);

            return new TokenInfo(userId, privileges);
        } catch (Exception e) {
            log.debug("JWT 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 从 Exchange 中验证并解析任意可用 Token
     *
     * @return TokenInfo 如果验证通过，否则返回 null
     */
    public static TokenInfo validateAndParseFromExchange(JWT jwt, ServerWebExchange exchange) {
        String token = extractAnyToken(exchange);
        if (token == null) {
            return null;
        }
        return validateAndParseToken(jwt, token);
    }
}
