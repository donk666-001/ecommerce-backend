package cn.ppsnav.expert;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 专家服务启动类（端口 8091）
 */
@SpringBootApplication
@MapperScan("cn.ppsnav.expert.mapper")
@EnableFeignClients(basePackages = {
        "cn.ppsnav.api.notification.client",
        "cn.ppsnav.api.user.client",
        "cn.ppsnav.api.consult.client"
})
public class ExpertApplication {
    public static void main(String[] args) {
        SpringApplication.run(ExpertApplication.class, args);
    }
}
