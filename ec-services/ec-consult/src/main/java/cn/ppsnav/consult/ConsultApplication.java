package cn.ppsnav.consult;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 咨询服务启动类（端口 8090）
 */
@SpringBootApplication
@MapperScan("cn.ppsnav.consult.mapper")
@EnableFeignClients(basePackages = {
        "cn.ppsnav.api.expert.client",
        "cn.ppsnav.api.ai.client",
        "cn.ppsnav.api.notification.client",
        "cn.ppsnav.api.user.client"
})
public class ConsultApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConsultApplication.class, args);
    }
}
