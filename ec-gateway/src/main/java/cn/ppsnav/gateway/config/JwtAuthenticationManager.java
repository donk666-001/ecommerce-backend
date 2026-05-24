package cn.ppsnav.gateway.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationManager implements ReactiveAuthenticationManager {

    @Override
    public @NotNull Mono<@NotNull Authentication> authenticate(@NotNull Authentication authentication) {
        // 如果能走到这里，说明在 Converter 中 JWT 已经验证通过
        // 直接返回认证成功的信息
        return Mono.just(authentication);
    }
}
