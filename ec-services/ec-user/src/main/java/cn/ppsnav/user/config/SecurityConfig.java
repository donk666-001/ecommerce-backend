package cn.ppsnav.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * ec-user 安全配置
 * 注册接口和内部 Feign 接口公开放行，其余接口需鉴权
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // 用户注册接口，公开访问
                .requestMatchers("/users/register").permitAll()
                // 内部 Feign 接口（ec-auth 调用），网关层隔离，此处放行
                .requestMatchers("/internal/**").permitAll()
                // 其余接口需要认证
                .anyRequest().authenticated()
            )
            // 关闭 CSRF（REST API 无需）
            .csrf(AbstractHttpConfigurer::disable)
            // 无状态，不使用 Session
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // 关闭默认 form 登录页
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable);

        return http.build();
    }
}