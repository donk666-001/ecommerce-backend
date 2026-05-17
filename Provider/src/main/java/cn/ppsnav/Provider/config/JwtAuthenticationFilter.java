package cn.ppsnav.Provider.config;

import cn.ppsnav.os.net.security.cookie.E_Cookie;
import cn.ppsnav.os.net.security.jwt.JWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JWT jwt;

    public JwtAuthenticationFilter(JWT jwt) {
        this.jwt = jwt;
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull FilterChain filterChain) throws ServletException, IOException {
        // 综合消息构建
        StringBuilder message = new StringBuilder();
        message.append(String.format("ip[%s] 请求访问路径[%s]，", request.getRemoteAddr(), request.getServletPath()));
        // 获取访问令牌
        String accessToken = JWT.getTokenFromCookie(request, E_Cookie.ACCESS);
        boolean isEmpty = Objects.isNull(accessToken) || accessToken.isEmpty();
        boolean hasValid = jwt.hasValid(accessToken);

        if (!isEmpty && hasValid) {
            // 获取用户身份
            String userId = jwt.getUserIdFromToken(accessToken);
            // 获取用户权限列表（需要将 Integer 类型的权限列表转换为 GrantedAuthority 集合）
            List<SimpleGrantedAuthority> authorities = jwt.getPrivilegesFromToken(accessToken).stream().map(privilege -> new SimpleGrantedAuthority(String.valueOf(privilege))).toList();

            // 设置认证信息
            // principal：认证主体，这里我们使用用户 ID
            // credentials：认证凭证，这里我们使用 null，因为我们已经验证过 token 的有效性，所以不需要凭证
            // authorities：权限列表
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } else {
            // TODO 处理无访问令牌或者访问令牌无效的情况
        }
        message.append(String.format("%s携带访问令牌%s", isEmpty ? "未" : "", isEmpty ? "" : hasValid ? "且有效" : "且无效"));
        log.info(message.toString());
        filterChain.doFilter(request, response);
    }
}