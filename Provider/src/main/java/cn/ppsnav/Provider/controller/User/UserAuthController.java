package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.os.net.security.jwt.JWT;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/user/auth")
@Tag(name = "用户-认证", description = "登录、注册、安全验证、注销")
public class UserAuthController {
    private final Cookie cookie;
    private final JWT jWT;

    public UserAuthController(Cookie cookie, JWT jWT) {
        this.cookie = cookie;
        this.jWT = jWT;
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户登录接口", tags = {"认证"})
    public Response.Stream<Object> login(HttpServletResponse response) {
        cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(1), "100,200")).addAccess();
        return new Response.Stream<>().success().setMessage("登录成功");
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口", tags = {"认证"})
    public Response.Stream<Object> register() {
        return new Response.Stream<>().success().setMessage("注册成功");
    }

    @GetMapping("refresh/cookie")
    @Operation(summary = "刷新令牌", description = "刷新令牌接口", tags = {"认证"})
    public Response.Stream<Object> refreshCookie(HttpServletResponse response, @RequestParam String type) {
        switch (type) {
            case "access":
                // TODO
                break;
            case "refresh":
                // TODO
                break;
            default:
                return new Response.Stream<>().error().setMessage("参数错误");
        }

        return new Response.Stream<>().success().setMessage("刷新成功");
    }
}
