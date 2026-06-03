package cn.ppsnav.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Configuration
@EnableWebFluxSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationManager authenticationManager;
    private final JwtAuthenticationConverter authenticationConverter;
    private final GatewaySecurityProperties securityProperties;

    public SecurityConfig(JwtAuthenticationManager authenticationManager, 
                         JwtAuthenticationConverter authenticationConverter,
                         GatewaySecurityProperties securityProperties) {
        this.authenticationManager = authenticationManager;
        this.authenticationConverter = authenticationConverter;
        this.securityProperties = securityProperties;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        // 1. 配置认证过滤器
        AuthenticationWebFilter authenticationWebFilter = new AuthenticationWebFilter(authenticationManager);
        authenticationWebFilter.setServerAuthenticationConverter(authenticationConverter);

        http
                // 🔥 2. 启用 CORS 支持（必须在 csrf 之前）
                .cors(cors -> cors.configurationSource(request -> {
                    // 使用 CorsConfig 中定义的 CORS 配置
                    return null; // 让 CorsWebFilter 处理
                }))
                // 3. 关闭 CSRF (网关一般不需要)
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // 3. 关闭 Session，使用无状态
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                // 4. 注入自定义的 JWT 认证过滤器 (在 AUTHENTICATION 之前执行)
                .addFilterAt(authenticationWebFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                // 5. 配置授权规则
                .authorizeExchange(exchanges -> exchanges.pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 白名单接口允许匿名访问（从配置中读取）
                        .pathMatchers(securityProperties.getWhiteList().toArray(new String[0])).permitAll()
                        // 公开内容接口（无需登录）
                        .pathMatchers("/circle/solar-term/current").permitAll()
                        .pathMatchers("/experts/recommend").permitAll()
                        // WebSocket 升级请求不携带 Bearer header，鉴权在 ec-consult STOMP 层完成
                        .pathMatchers("/ws/**").permitAll()
                        // 内部接口禁止从网关访问
                        .pathMatchers("/internal/**").denyAll()
                        // 其他所有接口需要认证
                        .anyExchange().authenticated())
                // 🔥 6. 核心修改：使用 Lambda 配置 exceptionHandling，替换默认的 401 和 403 处理器为空实现
                .exceptionHandling(exceptions -> exceptions
                        // 处理 401 未认证：什么都不做，防止修改已提交的 Response
                        .authenticationEntryPoint((exchange, ex) -> Mono.empty())
                        // 处理 403 无权限：什么都不做，防止修改已提交的 Response
                        .accessDeniedHandler((exchange, denied) -> Mono.empty()));

        log.info("====== Spring Security WebFilterChain 初始化成功 ======");
        return http.build();
    }
}
