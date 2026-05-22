package cn.ppsnav.auth;

import cn.ppsnav.api.user.client.UserFeignClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

/**
 * ec-auth 认证服务启动类
 * ComponentScan 额外扫描 efs-dt 的 Cookie/JWT 组件（cn.ppsnav.os.net.security）
 */
@SpringBootApplication
@EnableFeignClients(clients = UserFeignClient.class)
@ComponentScan(basePackages = {"cn.ppsnav.auth", "cn.ppsnav.os.net.security"})
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}