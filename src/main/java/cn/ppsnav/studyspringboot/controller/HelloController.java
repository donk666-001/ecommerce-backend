package cn.ppsnav.studyspringboot.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController // 标识为 REST 控制器（返回数据而非页面）
@RequestMapping("api") // 映射 /api 路径下的所有请求
public class HelloController {
    private static final Logger log = LoggerFactory.getLogger(HelloController.class);

    @GetMapping("hello")  // 映射 GET /hello 请求
    public String sayHello() {
        log.info("有人访问了 Hello");
        return "Hello, World!";
    }
}