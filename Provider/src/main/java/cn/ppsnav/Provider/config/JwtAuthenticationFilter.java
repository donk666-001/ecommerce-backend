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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JWT jwt;

    public JwtAuthenticationFilter(JWT jwt) {
        this.jwt = jwt;
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull FilterChain filterChain) throws ServletException, IOException {
        String accessPath = request.getServletPath();
        log.info("ip[{}] 请求访问[{}]接口", request.getRemoteAddr(), accessPath);
        boolean isEmpty;
        boolean hasValid;

        if (accessPath.equals("/user/auth/refresh/cookie")) {
            // 获取刷新令牌
            String refreshToken = JWT.getTokenFromCookie(request, E_Cookie.REFRESH);
            isEmpty = Objects.isNull(refreshToken) || refreshToken.isEmpty();
            hasValid = jwt.hasValid(refreshToken);
            if(!isEmpty && hasValid){
                String userId = jwt.getUserIdFromToken(refreshToken);
                List<SimpleGrantedAuthority> authorities = jwt.getPrivilegesFromToken(refreshToken).stream().map(privilege -> new SimpleGrantedAuthority(String.valueOf(privilege))).toList();
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.info("刷新令牌有效");
            }else{
                log.info("刷新令牌过期，登录信息失效，响应 403，用户需要重新登录");
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        } else if (accessPath.startsWith("/nacos/")) {
            // Nacos 配置中心，允许所有请求
            filterChain.doFilter(request, response);
            return;
        } else {
            // 获取访问令牌
            String accessToken = JWT.getTokenFromCookie(request, E_Cookie.ACCESS);
            isEmpty = Objects.isNull(accessToken) || accessToken.isEmpty();
            hasValid = jwt.hasValid(accessToken);

            if (!isEmpty && hasValid) {
                // 获取用户身份
                String userId = jwt.getUserIdFromToken(accessToken);
                // 获取用户权限列表（需要将 Integer 类型的权限列表转换为 GrantedAuthority 集合）
                List<SimpleGrantedAuthority> authorities = jwt.getPrivilegesFromToken(accessToken).stream().map(privilege -> new SimpleGrantedAuthority(String.valueOf(privilege))).toList();

//                log.info("用户ID：{}", userId);
//                log.info("用户权限：{}", authorities);

                // 设置认证信息
                // principal：认证主体，这里我们使用用户 ID
                // credentials：认证凭证，这里我们使用 null，因为我们已经验证过 token 的有效性，所以不需要凭证
                // authorities：权限列表
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.info("访问令牌有效");
            } else {
                // 过滤白名单
                AtomicBoolean hasWhitelist = new AtomicBoolean(false);
                Arrays.stream(SecurityConfig.AUTH_WHITELIST_START).toList().forEach(path -> {
                    if(accessPath.startsWith(path)){
                        hasWhitelist.set(true);
                    }
                });
                // 不在白名单才响应 401
                if(!hasWhitelist.get()){
                    log.info("访问令牌无效，响应 401（前端需尝试发送刷新令牌请求）");
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}