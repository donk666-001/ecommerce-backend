package cn.ppsnav.user.controller;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.core.util.JWT;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.common.core.util.StringUtil;
import cn.ppsnav.common.core.util.cookie.E_SameSite;
import cn.ppsnav.user.model.dto.LoginDTO;
import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import cn.ppsnav.user.service.UserService;
import cn.ppsnav.user.util.CookieUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "用户", description = "用户注册及信息查询")
public class UserController {

    private final UserService userService;
    private final JWT jWT = new JWT();

    @PostMapping("/users/register")
    @Operation(summary = "用户注册", description = "注册成功后签发双 Token 写入 HttpOnly Cookie")
    public Result<AuthBaseInfoVO> register(@Valid @RequestBody UserRegisterDTO dto, HttpServletResponse response) {
        log.info("已进入注册接口");
        AuthBaseInfoVO vo = userService.register(dto);
        log.info("注册结果，用户信息：{}", vo);
        // 设置双令牌
        setDoubleToken(response, vo);
        return Result.success(vo);
    }


    @PostMapping("/users/login")
    @Operation(summary = "用户登录", description = "登录成功后签发双 Token 写入 HttpOnly Cookie")
    public Response.Stream<AuthBaseInfoVO> login(@Valid @RequestBody LoginDTO dto, HttpServletResponse response) {
        log.info("已进入登录接口");
        Response.Stream<AuthBaseInfoVO> authBaseInfoVO = userService.login(dto);
        if (Objects.equals(authBaseInfoVO.getCode(), 200)) {
            AuthBaseInfoVO vo = authBaseInfoVO.getData();
            // 设置双令牌
            setDoubleToken(response, vo);
        }
        return authBaseInfoVO;
    }

    @GetMapping("/users/refresh")
    @Operation(summary = "刷新令牌", description = "刷新令牌")
    public Response.Stream<Object> refresh(HttpServletResponse response) {
        log.info("已进入刷新接口");
        // 获取刷新令牌
        Long userId = CookieUtil.getUserId();
        log.info("用户ID：{}", userId);
        if (Objects.isNull(userId)) {
            return Response.unauthorized("用户未认证或认证信息无效");
        }

        Response.Stream<AuthBaseInfoVO> result = userService.refresh(userId);
        if (!Objects.equals(result.getCode(), 200)) {
            // 清空双令牌
            clearDoubleToken(response);
            return new Response.Stream<>(result.getCode(), result.getMessage());
        }

        AuthBaseInfoVO vo = result.getData();
        // 刷新双令牌
        setDoubleToken(response, vo);
        return Response.success(vo);
    }

    @GetMapping("/users/info")
    @Operation(summary = "查询自身信息", description = "用户查询自身信息")
    public Response.Stream<UserInfoVO> getUserInfo() {
        // 从 SecurityContext 中获取用户ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        long userId;
        if (Objects.nonNull(authentication) && Objects.nonNull(authentication.getPrincipal())) {
            try {
                log.info("Security 授权对象：{}，权限列表：{}", authentication.getPrincipal(), authentication.getAuthorities());
                userId = Long.parseLong(authentication.getPrincipal().toString());
                return userService.getUserInfo(userId);
            } catch (NumberFormatException e) {
                log.error("用户ID格式错误：{}", authentication.getPrincipal());
                return Response.paramError("用户ID格式错误");
            }
        } else {
            return Response.unauthorized("用户未认证或认证信息无效");
        }
    }

    @PostMapping("/users/logout")
    @Operation(summary = "退出登录", description = "清除双 Token Cookie")
    public Response.Stream<Void> logout(HttpServletResponse response) {
        clearDoubleToken(response);
        return Response.success(null);
    }

    @GetMapping("/internal/users/{username}")
    @Operation(summary = "（内部）根据用户名查询用户", description = "仅供内部服务 Feign 调用，网关不对外暴露")
    public Result<UserInfoDTO> getUserByUsername(@PathVariable String username) {
        return Result.success(userService.getByUsername(username));
    }

    @GetMapping("/internal/users/by-id/{userId}")
    @Operation(summary = "（内部）根据 ID 查询用户", description = "仅供内部服务 Feign 调用，网关不对外暴露")
    public Result<UserInfoDTO> getUserById(@PathVariable Long userId) {
        return Result.success(userService.getUserById(userId));
    }

    // 设置双令牌
    private void setDoubleToken(HttpServletResponse response, AuthBaseInfoVO vo) {
        new CookieUtil().setResponse(response).setValue(jWT.createAccessToken(vo.getId().toString(), StringUtil.trimInclusive(vo.getPrivileges().toString()))).setPath("/").setAccessExp(jWT.getAccessExp() / 1000).setDomain("localhost").setSecure(true).setHttpOnly(true).setSameSite(E_SameSite.LAX).setAccessCookie()
                // 设置刷新令牌
                .setValue(jWT.createRefreshToken(vo.getId().toString())).setRefreshExp(jWT.getRefreshExp() / 1000).setSameSite(E_SameSite.STRICT).setRefreshCookie();
    }

    // 清空双令牌（通过设置 maxAge=0 删除 Cookie）
    private void clearDoubleToken(HttpServletResponse response) {
        // 清空访问令牌
        new CookieUtil()
                .setResponse(response)
                .setValue("")
                .setPath("/")
                .setDomain("localhost")
                .setSecure(true)
                .setHttpOnly(true)
                .setAccessExp(0)
                .setSameSite(E_SameSite.LAX)
                .setAccessCookie();
        // 清空刷新令牌
        new CookieUtil()
                .setResponse(response)
                .setValue("")
                .setPath("/")
                .setDomain("localhost")
                .setSecure(true)
                .setHttpOnly(true)
                .setRefreshExp(0)
                .setSameSite(E_SameSite.STRICT)
                .setRefreshCookie();
    }
}