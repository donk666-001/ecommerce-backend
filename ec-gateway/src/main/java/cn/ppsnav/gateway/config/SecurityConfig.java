package cn.ppsnav.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Slf4j
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final JwtAuthenticationManager authenticationManager;
    private final JwtAuthenticationConverter authenticationConverter;

    public SecurityConfig(JwtAuthenticationManager authenticationManager, JwtAuthenticationConverter authenticationConverter) {
        this.authenticationManager = authenticationManager;
        this.authenticationConverter = authenticationConverter;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        // 1. 配置认证过滤器
        AuthenticationWebFilter authenticationWebFilter = new AuthenticationWebFilter(authenticationManager);
        authenticationWebFilter.setServerAuthenticationConverter(authenticationConverter);

        http
                // 2. 关闭 CSRF (网关一般不需要)
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // 3. 关闭 Session，使用无状态
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                // 4. 注入自定义的 JWT 认证过滤器 (在 AUTHENTICATION 之前执行)
                .addFilterAt(authenticationWebFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                // 5. 配置授权规则
                .authorizeExchange(exchanges -> exchanges
                        // 白名单接口允许匿名访问
                        .pathMatchers("/auth/login", "/users/register", "/users/base").permitAll()
                        // 内部接口禁止从网关访问
//                        .pathMatchers("/internal/**").denyAll()
                        // 其他所有接口需要认证
                        .anyExchange().authenticated()
                );
        log.info("====== Spring Security WebFilterChain 初始化成功 ======"); // 添加这行
        return http.build();
    }
}
