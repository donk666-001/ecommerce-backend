package cn.ppsnav.auth.controller;

import cn.ppsnav.api.auth.dto.LoginRequestDTO;
import cn.ppsnav.api.auth.dto.TokenResponseDTO;
import cn.ppsnav.auth.service.AuthService;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.os.net.security.cookie.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器：处理用户登录，签发 JWT Cookie
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    /** 认证业务服务 */
    private final AuthService authService;

    /** efs-dt Cookie 工具，向响应写入 HttpOnly JWT Cookie */
    private final Cookie cookie;

    /**
     * 用户登录接口
     * 校验成功后签发双 Token，以 HttpOnly Cookie 形式写入响应
     *
     * @param request  登录请求（username + password）
     * @param response HTTP 响应，用于写 Cookie
     * @return 操作结果（Token 通过 Cookie 返回，Body 不携带敏感信息）
     */
    @PostMapping("/login")
    public Result<Void> login(@RequestBody @Valid LoginRequestDTO request, HttpServletResponse response) {
        // 1. 执行登录校验，获取双 Token
        TokenResponseDTO tokenResponse = authService.login(request);
        log.info("用户 [{}] 登录成功，写入 Cookie", request.getUsername());

        // 2. 将访问令牌写入 Access Cookie
        cookie.withResponse(response).setValue(tokenResponse.getAccessToken()).addAccess();

        // 3. 将刷新令牌写入 Refresh Cookie
        cookie.withResponse(response).setValue(tokenResponse.getRefreshToken()).addRefresh();

        return Result.success();
    }
}