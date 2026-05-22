package cn.ppsnav.user.controller;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.security.jwt.JwtUtil;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.user.config.JwtProperties;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.RegisterVO;
import cn.ppsnav.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "用户", description = "用户注册及信息查询")
public class UserController {

    private final UserService userService;
    private final Cookie cookie;
    private final JwtUtil jwtUtil;
    private final JwtProperties jwtProperties;

    @GetMapping("/users/base")
    @Operation(summary = "测试接口",description = "临时测试，演示Response的响应")
    public Response.Stream<Object> checkConnection(){
        User user = new User();
        user.setId(1L);
        user.setNickname("测试用户1");
        user.setEmail("2714@qq.com");
        return Response.success().setData(user);
    }


    @PostMapping("/users/register")
    @Operation(summary = "用户注册", description = "注册成功后签发双 Token 写入 HttpOnly Cookie")
    public Result<RegisterVO> register(@Valid @RequestBody UserRegisterDTO dto, HttpServletResponse response) {
        RegisterVO vo = userService.register(dto);
        log.info("用户注册成功，开始签发 Token，用户 ID：{}", vo.getId());
        String accessToken = jwtUtil.generateToken(vo.getId(), "ROLE_USER", jwtProperties.getAccessExp());
        String refreshToken = jwtUtil.generateToken(vo.getId(), "ROLE_USER", jwtProperties.getRefreshExp());
        cookie.withResponse(response).setValue(accessToken).addAccess();
        cookie.withResponse(response).setValue(refreshToken).addRefresh();
        return Result.success(vo);
    }

    @GetMapping("/internal/users/{username}")
    @Operation(summary = "（内部）根据用户名查询用户", description = "仅供 ec-auth Feign 调用，不对外暴露")
    public Result<UserInfoDTO> getUserByUsername(@PathVariable String username) {
        return Result.success(userService.getByUsername(username));
    }
}