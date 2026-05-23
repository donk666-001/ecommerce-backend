package cn.ppsnav.common.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 网关认证过滤器 - 从请求头解析用户信息
 * 用于下游微服务自动获取网关传递的用户身份
 */
@Slf4j
public class GatewayAuthFilter extends OncePerRequestFilter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_PRIVILEGES = "X-User-Privileges";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String userId = request.getHeader(HEADER_USER_ID);
        String privileges = request.getHeader(HEADER_PRIVILEGES);

        log.info("[GatewayAuthFilter] 获取用户信息: userId={}, privileges={}", userId, privileges);

        if (userId != null) {
            List<SimpleGrantedAuthority> authorities = null;
            if (privileges != null && !privileges.isEmpty()) {
                authorities = Arrays.stream(privileges.split(","))
                        .map(p -> new SimpleGrantedAuthority("ROLE_" + p.trim()))
                        .collect(Collectors.toList());
            }

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            auth.setDetails(request);
            SecurityContextHolder.getContext().setAuthentication(auth);

            log.info("[GatewayAuthFilter] 认证成功: {}", auth);
        }

        filterChain.doFilter(request, response);
    }
}
