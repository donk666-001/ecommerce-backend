package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.Provider.model.dto.User.RegisterDTO;
import cn.ppsnav.Provider.model.vo.UserBaseInfoVO;
import cn.ppsnav.Provider.service.UserService;
import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.os.net.security.jwt.JWT;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/user/auth")
@Tag(name = "用户-认证", description = "登录、注册、安全验证、注销")
public class UserAuthController {
    private final Cookie cookie;
    private final JWT jWT;
    private final UserService userService;

    public UserAuthController(Cookie cookie, JWT jWT, UserService userService) {
        this.cookie = cookie;
        this.jWT = jWT;
        this.userService = userService;
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户登录接口", tags = {"认证"})
    public Response.Stream<Object> login(HttpServletResponse response) {
        cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(1), "100,200")).addAccess();
        cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(1), "100,200")).addRefresh();
        return new Response.Stream<>().success().setMessage("登录成功");
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口", tags = {"认证"})
    public Response.Stream<Object> register(HttpServletResponse response, @Valid @RequestBody RegisterDTO registerDTO) {
        try {
            UserBaseInfoVO userBaseInfoVO = userService.register(registerDTO);
            log.info("用户注册成功，响应信息：{}", userBaseInfoVO);

            // 添加双令牌
            // TODO：后续需要加上权限列表
            cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(userBaseInfoVO.getId()), null)).addAccess();
            cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(userBaseInfoVO.getId()), null)).addRefresh();

            return new Response.Stream<>().success().setMessage("注册成功").setData(userBaseInfoVO);
        } catch (RuntimeException e) {
            log.warn("用户注册失败：{}", e.getMessage());
            return new Response.Stream<>().error().setMessage(e.getMessage());
        } catch (Exception e) {
            log.error("用户注册异常", e);
            return new Response.Stream<>().error().setMessage("注册失败，请稍后重试");
        }
    }

    @GetMapping("refresh/cookie")
    @Operation(summary = "刷新令牌", description = "刷新令牌接口", tags = {"认证"})
    public Response.Stream<Object> refreshCookie(HttpServletResponse response) {
        // 用户 ID 不变，但是用户权限，需要重新查数据库。
        cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(1), "100,200")).addAccess();
        cookie.withResponse(response).setValue(jWT.createAccessToken(String.valueOf(1), "100,200")).addRefresh();
        return new Response.Stream<>().success().setMessage("刷新成功");
    }
}
