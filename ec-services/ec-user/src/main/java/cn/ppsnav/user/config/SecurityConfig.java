package cn.ppsnav.user.config;

import org.springframework.context.annotation.Configuration;

/**
 * 安全配置
 * 注意：网关认证逻辑已迁移到 ec-common-security 的 GatewayAuthAutoConfiguration
 * 通过配置 ppsnav.security.gateway-auth.enabled=true 自动启用（默认开启）
 * 如需自定义权限控制，可在此类中覆盖配置
 */
@Configuration
public class SecurityConfig {
    // 认证逻辑已自动配置，无需重复定义
}
