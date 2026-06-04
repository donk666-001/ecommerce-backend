package cn.ppsnav.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.ai.model.deepseek.autoconfigure.DeepSeekChatAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 排除 DeepSeekChatAutoConfiguration：该自动配置依赖 Spring Boot 3.x 的
 * RestClientAutoConfiguration，在 Spring Boot 4.x 中已被移除，需手动配置。
 */
@SpringBootApplication(exclude = {DeepSeekChatAutoConfiguration.class})
@MapperScan("cn.ppsnav.ai.mapper")
@EnableFeignClients(basePackages = {
        "cn.ppsnav.api.content.client",
        "cn.ppsnav.api.product.client"
})
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
