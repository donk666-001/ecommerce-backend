package cn.ppsnav.circle;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 圈内首页服务启动类（端口 8089） */
@Slf4j
@SpringBootApplication
public class CircleApplication {
    public static void main(String[] args) {
        SpringApplication.run(CircleApplication.class, args);
        log.info("圈内首页服务启动成功");
    }
}
