package cn.ppsnav.auth.controller;

import cn.ppsnav.api.auth.dto.LoginRequestDTO;
import cn.ppsnav.api.auth.dto.TokenResponseDTO;
import cn.ppsnav.auth.service.AuthService;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.core.util.cookie.Cookie;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户登录、JWT 签发与刷新")
public class AuthController {

    private final Cookie cookie = new Cookie();
    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "校验用户名和密码，签发双 Token 写入 HttpOnly Cookie")
    public Result<Void> login(@RequestBody @Valid LoginRequestDTO request, ServerWebExchange serverWebExchange) {
        TokenResponseDTO tokenResponse = authService.login(request);
        log.info("用户 [{}] 登录成功，写入 Cookie", request.getUsername());
//        cookie.withExchange(serverWebExchange).setValue(tokenResponse.getAccessToken()).addAccess();
//        cookie.withExchange(serverWebExchange).setValue(tokenResponse.getRefreshToken()).addRefresh();

        return Result.success();
    }
}