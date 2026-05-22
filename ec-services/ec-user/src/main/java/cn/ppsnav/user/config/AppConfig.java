package cn.ppsnav.user.config;

import cn.ppsnav.common.security.jwt.JwtUtil;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * ec-user 应用级 Bean 配置
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class AppConfig {

    /**
     * 密码加密器，用于注册时对密码进行 BCrypt 哈希
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * JWT 工具类，使用与 ec-auth、网关相同的 secret，保证 token 全局可验证
     */
    @Bean
    public JwtUtil jwtUtil(JwtProperties props) {
        return new JwtUtil(props.getSecret());
    }
}