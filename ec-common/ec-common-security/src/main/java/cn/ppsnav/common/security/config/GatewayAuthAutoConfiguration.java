package cn.ppsnav.common.security.config;

import cn.ppsnav.common.security.exception.ServiceExceptionHandler;
import cn.ppsnav.common.security.filter.GatewayAuthFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

/**
 * 网关认证自动配置
 * 开启后自动从请求头解析用户信息并设置到 SecurityContext
 *
 * 使用方式：
 * 1. 引入 ec-common-security 依赖
 * 2. 配置：ppsnav.security.gateway-auth.enabled=true
 */
@Slf4j
@Configuration
@EnableWebSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "ppsnav.security.gateway-auth", name = "enabled", havingValue = "true", matchIfMissing = true)
@Import(ServiceExceptionHandler.class)
public class GatewayAuthAutoConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.info("[GatewayAuthAutoConfiguration] 初始化网关认证模式");

        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()
            )
            .addFilterBefore(new GatewayAuthFilter(), BasicAuthenticationFilter.class);

        return http.build();
    }
}
