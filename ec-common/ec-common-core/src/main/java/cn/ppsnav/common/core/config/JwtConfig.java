package cn.ppsnav.common.core.config;

import cn.ppsnav.common.core.util.JWT;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JWT 工具类配置
 * 确保全局只有一个 JWT 实例，避免 Metaspace 内存溢出
 */
@Configuration
public class JwtConfig {

    @Bean
    public JWT jwt() {
        return new JWT();
    }
}
