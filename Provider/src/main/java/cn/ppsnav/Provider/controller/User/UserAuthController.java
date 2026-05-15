package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.Provider.config.JWTConfig;
import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user/auth")
@Tag(name = "用户-认证", description = "登录、注册、安全验证、注销")
public class UserAuthController {

    @Autowired
    private JWTConfig jwtConfig;

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户登录接口", tags = {"认证"})
    public Response.Stream<Object> login(HttpServletResponse response) {
        String userId = "user123";

        Map<String, Object> claims = new HashMap<>();
        claims.put("username", "testUser");
        claims.put("role", "USER");

        String token = jwtConfig.generateToken(userId, claims);

        Cookie cookie = new Cookie("JWT_TOKEN", token);
        cookie.setPath("/e-commerce/api");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(86400);
        response.addCookie(cookie);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", userId);

        return new Response.Stream<>().success().setMessage("登录成功").setData(data);
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口", tags = {"认证"})
    public Response.Stream<Object> register() {
        return new Response.Stream<>().success().setMessage("注册成功");
    }
}
