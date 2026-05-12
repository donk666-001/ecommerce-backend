package cn.ppsnav.ECommerce.controller;

import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.HashMap;

@RestController
@RequestMapping("api")
@Tag(name = "基础服务", description = "包含服务检测与注册等分布式基础功能")
public class BaseController {
    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    @GetMapping("checkStart")
    @Operation(summary = "主服务状态检测", description = "检测主服务是否正常启动")
    public Response.Stream<Object> sayHello() {
        log.info("有客户端访问");
        return Response.success().setMessage("服务运行中").setData(new HashMap<>());
    }

    @GetMapping("register/server")
    @Operation(summary = "服务注册", description = "将分布式服务注册到主服务系统中")
    public Response.Stream<Object> registerServer(@RequestParam String serverName, @RequestParam String host, @RequestParam int port) {
        System.out.printf("服务名%s", serverName);
        return Response.success().setMessage("服务注册成功");
    }

    @GetMapping("send/p2p")
    @Operation(summary = "发送P2P消息", description = "发送P2P消息给指定服务")
    public Response.Stream<Object> sendP2PMessage(@RequestParam String serverName, @RequestParam String message) {
        System.out.printf("发送P2P消息给服务%s：%s", serverName, message);
        return Response.success().setMessage("发送成功");
    }

    @GetMapping("redirect/ipv6")
    @Operation(summary = "重定向到IPv6地址", description = "将请求重定向到IPv6链路本地地址")
    public void redirectToIPv6(HttpServletResponse response) throws IOException {
        // 【ShadowAbyss】：MacOS-宿舍-ipv6
//        String ipv6Url = "http://[fe80::1c75:c3fa:3c91:8b62]:3000/api/checkStart";
        // 【ShadowAbyss】：MacOS-实II-201-ipv6
        String ipv6Url = "http://[fe80::ceb:3930:1894:c627%en1]:3000/api/checkStart";
        System.out.printf("重定向到 checkStart 接口：%s", ipv6Url);
        response.sendRedirect(ipv6Url);
    }
}
