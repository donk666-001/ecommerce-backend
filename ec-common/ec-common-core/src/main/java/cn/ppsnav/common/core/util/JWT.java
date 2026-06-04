package cn.ppsnav.common.core.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
@Data
@Accessors(chain = true)
public class JWT {
    /**
     * 密钥
     */
    private final SecretKey secretKey;
    /**
     * 访问令牌有效期（毫秒）
     * 30 分钟
     */
    private final Long accessExp = 1000 * 60 * 30L;
    /**
     * 刷新令牌有效期（毫秒）
     * 2 天
     */
    private final Long refreshExp = 1000 * 60 * 60 * 24 * 2L;
    
    /**
     * 预创建的 JwtParser 实例，避免每次调用都重新构建导致 Metaspace 溢出
     */
    private final JwtParser jwtParser;

    public JWT() {
        // 构造时，自动生成密钥（字节版）
        this.secretKey = Keys.hmacShaKeyFor("YourSuperSecretKeyForECommerce2026ChangeThisInProduction".getBytes(StandardCharsets.UTF_8));
        // 预创建 parser 实例，避免重复构建
        this.jwtParser = Jwts.parser().verifyWith(secretKey).build();
    }

    /**
     * 获取密钥信息
     */
    public HashMap<String, Object> getSecretKeyInfos() {
        return new HashMap<>() {{
            put("algorithm", secretKey.getAlgorithm());
            put("encoded", secretKey.getEncoded());
            put("format", secretKey.getFormat());
        }};
    }


    /**
     * 生成访问令牌
     */
    public String createAccessToken(String userId, String privileges) {
        Date now = new Date();
        Date accessExpiryDate = new Date(now.getTime() + accessExp);

        return Jwts.builder()
                .issuer("ppsnav")
                .subject(userId)
                .issuedAt(now)
                .expiration(accessExpiryDate)
                .claim("privileges", privileges)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 生成刷新令牌
     */
    public String createRefreshToken(String userId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExp);

        return Jwts.builder()
                .subject(userId)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析令牌
     */
    public Claims parseToken(String token) {
        return jwtParser.parseSignedClaims(token).getPayload();
    }

    /**
     * 获取用户ID
     */
    public String getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }


    /**
     * 获取用户权限列表
     */
    public List<Integer> getPrivilegesFromToken(String token) {
        String privileges = parseToken(token).get("privileges", String.class);
        if (Objects.isNull(privileges) || privileges.isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.stream(privileges.split(",")).map(Integer::parseInt).toList();
    }


    /**
     * 验证令牌
     */
    public boolean hasValid(String token) {
        try {
            // 使用预创建的 parser 实例，避免重复构建
            jwtParser.parseSignedClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            // 明确捕获过期异常
            return false;
        } catch (Exception e) {
            // 其他异常（签名错误、格式错误等）
            return false;
        }
    }
}
