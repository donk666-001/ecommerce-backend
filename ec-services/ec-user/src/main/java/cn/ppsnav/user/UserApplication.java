package cn.ppsnav.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

/**
 * ec-user 用户服务启动类
 * ComponentScan 额外扫描 efs-dt 的 Cookie/JWT 组件（cn.ppsnav.os.net.security）
 */
@Slf4j
@SpringBootApplication
@EnableFeignClients(basePackages = "cn.ppsnav.api.product.client")
public class UserApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
        log.info("用户服务启动成功");
    }
}