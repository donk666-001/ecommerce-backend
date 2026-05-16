package cn.ppsnav.Provider.config;

import cn.ppsnav.os.net.security.jwt.JWT;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@Data
public class JWTConfig {
    @Bean
    @ConfigurationProperties(prefix = "jwt")
    public JWT jwt() {
        log.info("[自动装配]JWT");
        return new JWT();
    }
}