package cn.ppsnav.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * ec-user 应用级 Bean 配置
 */
@Configuration
public class AppConfig {

    /**
     * 密码加密器，用于注册时对密码进行 BCrypt 哈希
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}