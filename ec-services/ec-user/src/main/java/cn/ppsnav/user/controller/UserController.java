package cn.ppsnav.user.controller;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.starter.entity.security.JWT;
import cn.ppsnav.starter.entity.security.cookie.E_Cookie;
import cn.ppsnav.starter.entity.security.cookie.E_SameSite;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.RegisterVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import cn.ppsnav.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "用户", description = "用户注册及信息查询")
public class UserController {

    private final UserService userService;
    private final JWT jWT;

    @GetMapping("/users/base")
    @Operation(summary = "临时测试接口", description = "临时测试，演示Response的响应")
    public Response.Stream<Object> checkConnection() {
        User user = new User();
        user.setId(1L);
        user.setNickname("测试用户1");
        user.setEmail("2714@qq.com");
        log.info("用户信息：{}", user);
        return Response.success().setData(user);
    }

    @PostMapping("/users/register")
    @Operation(summary = "用户注册", description = "注册成功后签发双 Token 写入 HttpOnly Cookie")
    public Result<RegisterVO> register(@Valid @RequestBody UserRegisterDTO dto, HttpServletResponse response) {
        log.info("已进入注册接口");
        RegisterVO vo = userService.register(dto);
        log.info("注册结果，用户信息：{}", vo);

        // 设置访问令牌
        ResponseCookie responseCookie = ResponseCookie.from(E_Cookie.ACCESS.toString(), jWT.createAccessToken(vo.getId().toString(), vo.getPrivileges().toString())).path("/").maxAge(jWT.getAccessExp()).domain("localhost").secure(true).httpOnly(true).sameSite(E_SameSite.LAX.toString()).build();
        response.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());

        // 设置刷新令牌
        responseCookie = ResponseCookie.from(E_Cookie.REFRESH.toString(), jWT.createRefreshToken(vo.getId().toString())).path("/").maxAge(jWT.getRefreshExp()).domain("localhost").secure(true).httpOnly(true).sameSite(E_SameSite.LAX.toString()).build();
        response.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());

        return Result.success(vo);
    }

    @GetMapping("/users/info")
    @Operation(summary = "查询自身信息", description = "用户查询自身信息")
    public Response.Stream<Object> getUserInfo() {
        // 从 SecurityContext 中获取用户ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        Long userId = null;
        if (authentication != null && !"anonymousUser".equals(authentication.getPrincipal())) {
            try {
                userId = Long.valueOf(authentication.getPrincipal().toString());
                log.info("开始获取用户信息：{}", userId);
                UserInfoVO vo = userService.getUserInfo(userId);
                return Response.success().setData(vo);
            } catch (NumberFormatException e) {
                log.error("用户ID格式错误：{}", authentication.getPrincipal());
                return Response.paramError("用户ID格式错误");
            }
        }

        log.warn("用户未认证或认证信息无效");
        return Response.error("用户未认证或认证信息无效");
    }

    @GetMapping("/internal/users/{username}")
    @Operation(summary = "（内部）根据用户名查询用户", description = "仅供 ec-auth Feign 调用，不对外暴露")
    public Result<UserInfoDTO> getUserByUsername(@PathVariable String username) {
        return Result.success(userService.getByUsername(username));
    }
}