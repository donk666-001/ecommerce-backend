package cn.ppsnav.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * ec-user 用户服务启动类
 * ComponentScan 额外扫描 efs-dt 的 Cookie/JWT 组件（cn.ppsnav.os.net.security）
 */
@SpringBootApplication
@ComponentScan(basePackages = {"cn.ppsnav.user", "cn.ppsnav.os.net.security"})
public class UserApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}