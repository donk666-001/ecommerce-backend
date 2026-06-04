package cn.ppsnav.expert;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 专家服务启动类（端口 8091）
 */
@Slf4j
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
        log.info("专家服务启动成功");
    }
}
