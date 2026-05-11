package cn.ppsnav.ECommerce.controller;

import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api")
@Tag(name="基础服务",description = "包含服务检测与注册等分布式基础功能")
public class BaseController {
    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    @GetMapping("checkStart")
    @Operation(summary = "主服务状态检测",description = "检测主服务是否正常启动")
    public Response.Stream<Object> sayHello() {
        return Response.success().setMessage("服务运行中");
    }

    @GetMapping("register/server")
    @Operation(summary = "服务注册",description = "将分布式服务注册到主服务系统中")
    public Response.Stream<Object> registerServer(@RequestParam String serverName) {
        System.out.printf("服务名%s", serverName);
        return Response.success().setMessage("服务注册成功");
    }
}
