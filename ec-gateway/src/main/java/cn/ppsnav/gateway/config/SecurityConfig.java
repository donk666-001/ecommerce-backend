package cn.ppsnav.gateway.config;

import cn.ppsnav.common.core.util.Response;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
    private final ObjectMapper objectMapper = new ObjectMapper();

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
                // 🔥 6. 异常处理：返回结构化 JSON 错误响应（而非空 body）
                .exceptionHandling(exceptions -> exceptions
                        // 处理 401 未认证：返回 JSON 格式错误信息
                        .authenticationEntryPoint((exchange, ex) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            try {
                                byte[] bytes = objectMapper.writeValueAsBytes(
                                        Response.paramError("Token无效或已过期，请重新登录").setCode(401));
                                DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
                                return exchange.getResponse().writeWith(Mono.just(buffer));
                            } catch (JsonProcessingException e) {
                                log.error("构建401错误响应JSON失败", e);
                                return exchange.getResponse().setComplete();
                            }
                        })
                        // 处理 403 无权限：返回 JSON 格式错误信息
                        .accessDeniedHandler((exchange, denied) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            try {
                                byte[] bytes = objectMapper.writeValueAsBytes(
                                        Response.paramError("无权限访问该资源").setCode(403));
                                DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
                                return exchange.getResponse().writeWith(Mono.just(buffer));
                            } catch (JsonProcessingException e) {
                                log.error("构建403错误响应JSON失败", e);
                                return exchange.getResponse().setComplete();
                            }
                        }));

        log.info("====== Spring Security WebFilterChain 初始化成功 ======");
        return http.build();
    }
}
