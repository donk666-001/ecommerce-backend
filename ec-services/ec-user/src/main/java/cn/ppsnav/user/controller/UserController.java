package cn.ppsnav.user.controller;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.security.jwt.JwtUtil;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.user.config.JwtProperties;
import cn.ppsnav.user.model.vo.RegisterVO;
import cn.ppsnav.user.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器：对外提供注册接口，对内提供 Feign 查询接口
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class UserController {

    /** 用户业务服务 */
    private final UserService userService;

    /** efs-dt Cookie 工具，向响应写入 HttpOnly JWT Cookie */
    private final Cookie cookie;

    /** JWT 工具类（ec-common-security），与 ec-auth、网关使用同一套签发逻辑 */
    private final JwtUtil jwtUtil;

    /** JWT 配置（有效期等），读自 application.yaml */
    private final JwtProperties jwtProperties;

    /**
     * 用户注册接口
     * 注册成功后签发双 Token，以 HttpOnly Cookie 形式写入响应
     *
     * @param dto      注册请求参数（username/password/email/nickname）
     * @param response HTTP 响应，用于写 Cookie
     * @return 注册成功的用户基本信息（id/username/nickname）
     */
    @PostMapping("/users/register")
    public Result<RegisterVO> register(@Valid @RequestBody UserRegisterDTO dto, HttpServletResponse response) {
        // 1. 执行注册逻辑
        RegisterVO vo = userService.register(dto);
        log.info("用户注册成功，开始签发 Token，用户 ID：{}", vo.getId());

        // 2. 签发访问令牌（短有效期）和刷新令牌（长有效期）
        String accessToken = jwtUtil.generateToken(vo.getId(), "ROLE_USER", jwtProperties.getAccessExp());
        String refreshToken = jwtUtil.generateToken(vo.getId(), "ROLE_USER", jwtProperties.getRefreshExp());

        // 3. 将双 Token 写入 HttpOnly Cookie
        cookie.withResponse(response).setValue(accessToken).addAccess();
        cookie.withResponse(response).setValue(refreshToken).addRefresh();

        return Result.success(vo);
    }

    /**
     * 内部接口：根据用户名查询用户完整信息
     * 仅供 ec-auth 通过 Feign 调用，不对外暴露
     *
     * @param username 用户名
     * @return 包含密码哈希和角色的用户信息（DTO）
     */
    @GetMapping("/internal/users/{username}")
    public Result<UserInfoDTO> getUserByUsername(@PathVariable String username) {
        return Result.success(userService.getByUsername(username));
    }
}