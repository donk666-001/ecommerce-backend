package cn.ppsnav.Provider.config;

import cn.ppsnav.os.net.security.cookie.Cookie;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class CookieConfig {
    @Value("${server.servlet.context-path:}")
    private String contextPath;
    @Value("${jwt.access-exp:}")
    private Long accessExp;
    @Value("${jwt.refresh-exp:}")
    private Long refreshExp;

    @Bean
    public Cookie cookie() {
        Cookie cookie = new Cookie();
        if (!contextPath.isEmpty()) {
            cookie.setPath(contextPath);
        }
        if (accessExp != null) {
            cookie.setAccessExp(accessExp);
        }
        if (refreshExp != null) {
            cookie.setRefreshExp(refreshExp);
        }
        log.info("[自动装配]Cookie: {}", cookie);
        return cookie;
    }
}
