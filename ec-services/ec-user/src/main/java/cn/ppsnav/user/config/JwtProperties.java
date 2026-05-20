package cn.ppsnav.user.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置属性，读取 application.yaml 中 jwt.* 前缀的配置
 */
@Data
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** JWT 签名密钥，需与网关、ec-auth 保持一致 */
    private String secret;

    /** 访问令牌有效期（毫秒） */
    private long accessExp;

    /** 刷新令牌有效期（毫秒） */
    private long refreshExp;
}