package cn.ppsnav.Provider.controller;

import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;

@Slf4j
@RestController
@Tag(name = "基础服务", description = "包含服务检测与注册等分布式基础功能")
public class BaseController {
    @GetMapping("checkStart")
    @Operation(summary = "主服务状态检测", description = "检测主服务是否正常启动")
    public Response.Stream<Object> checkStart(HttpServletRequest request) {
        log.info("[{}]访问了接口：{}\n", request.getRemoteAddr(), request.getRequestURI());
        return Response.success().setMessage("服务运行中").setData(new HashMap<>());
    }
}
