package cn.ppsnav.api.auth.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录/注册成功后的 Token 响应 DTO
 * 包含访问令牌（短期）和刷新令牌（长期）
 */
@Data
@NoArgsConstructor
public class TokenResponseDTO {

    /** 访问令牌（Access Token），用于日常接口鉴权 */
    private String accessToken;

    /** 刷新令牌（Refresh Token），用于续签访问令牌 */
    private String refreshToken;

    /** Token 类型，固定为 Bearer */
    private String tokenType;

    /** 访问令牌有效期（毫秒） */
    private Long expiresIn;

    /**
     * 工厂方法：构建包含双 Token 的响应对象
     *
     * @param accessToken  访问令牌
     * @param refreshToken 刷新令牌
     * @param expiresIn    访问令牌有效期（毫秒）
     */
    public static TokenResponseDTO of(String accessToken, String refreshToken, long expiresIn) {
        TokenResponseDTO dto = new TokenResponseDTO();
        dto.setAccessToken(accessToken);
        dto.setRefreshToken(refreshToken);
        dto.setTokenType("Bearer");
        dto.setExpiresIn(expiresIn);
        return dto;
    }
}