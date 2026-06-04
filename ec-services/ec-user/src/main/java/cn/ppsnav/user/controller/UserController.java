package cn.ppsnav.user.controller;

import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.core.util.JWT;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.common.core.util.StringUtil;
import cn.ppsnav.common.core.util.cookie.E_SameSite;
import cn.ppsnav.user.model.dto.ChangePasswordDTO;
import cn.ppsnav.user.model.dto.LoginDTO;
import cn.ppsnav.user.model.dto.UpdateProfileDTO;
import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import cn.ppsnav.user.service.UserService;
import cn.ppsnav.user.util.CookieUtil;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "用户", description = "用户注册及信息查询")
public class UserController {

    private final UserService userService;
    private final JWT jwt;
    private final StringRedisTemplate redisTemplate;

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
    @SentinelResource(
            value = "userLogin",
            blockHandler = "handleLoginBlock",
            fallback = "handleLoginFallback"
    )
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
    @SentinelResource(
            value = "userRefreshToken",
            blockHandler = "handleRefreshBlock",
            fallback = "handleRefreshFallback"
    )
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

    @PutMapping("/users/profile")
    @Operation(summary = "更新个人资料", description = "支持更新昵称、性别、邮箱和手机号，null 字段不更新")
    public Result<Void> updateProfile(@RequestBody UpdateProfileDTO dto) {
        long userId = getAuthenticatedUserId();
        userService.updateProfile(userId, dto);
        return Result.success();
    }

    @PutMapping("/users/password")
    @Operation(summary = "修改密码", description = "校验当前密码后更新为新密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        long userId = getAuthenticatedUserId();
        userService.changePassword(userId, dto);
        return Result.success();
    }

    @PostMapping(value = "/users/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传头像", description = "上传当前登录用户头像，支持 JPG、PNG、WEBP、GIF，最大 5MB")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        long userId = getAuthenticatedUserId();
        return Result.success(userService.updateAvatar(userId, file));
    }

    @GetMapping("/users/avatar-files/{filename:.+}")
    @Operation(summary = "访问头像文件", description = "返回用户上传的头像图片")
    public ResponseEntity<Resource> getAvatar(@PathVariable String filename) {
        Resource resource = userService.loadAvatar(filename);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(userService.getAvatarContentType(filename)))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=604800")
                .body(resource);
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

    @GetMapping("/internal/users/by-role/{roleCode}")
    @Operation(summary = "（内部）按角色码查询用户列表", description = "仅供内部服务 Feign 调用，网关不对外暴露")
    public Result<List<UserInfoDTO>> getUsersByRoleCode(@PathVariable int roleCode) {
        return Result.success(userService.getUsersByRoleCode(roleCode));
    }

    @PutMapping("/internal/users/{userId}/privileges")
    @Operation(summary = "（内部）更新用户权限码", description = "仅供 ec-expert 审核通过后调用，网关不对外暴露")
    public Result<Void> updatePrivileges(@PathVariable Long userId,
                                         @RequestBody UpdatePrivilegesDTO dto) {
        userService.updatePrivileges(userId, dto);
        return Result.success();
    }

    // 设置双令牌
    private void setDoubleToken(HttpServletResponse response, AuthBaseInfoVO vo) {
        // 1. 获取旧 Token（如果存在）并加入 Redis 黑名单
        String oldAccessToken = CookieUtil.getCookieValue("Access_Cookie");
        if (oldAccessToken != null && !oldAccessToken.isEmpty()) {
            long remainingTime = getRemainingTime(oldAccessToken);
            if (remainingTime > 0) {
                redisTemplate.opsForValue().set("blacklist:access:" + oldAccessToken, "invalid", remainingTime, TimeUnit.SECONDS);
            }
        }

        String oldRefreshToken = CookieUtil.getCookieValue("Refresh_Cookie");
        if (oldRefreshToken != null && !oldRefreshToken.isEmpty()) {
            long remainingTime = getRemainingTime(oldRefreshToken);
            if (remainingTime > 0) {
                redisTemplate.opsForValue().set("blacklist:refresh:" + oldRefreshToken, "invalid", remainingTime, TimeUnit.SECONDS);
            }
        }

        // 2. 动态决定 Secure 和 Domain
        boolean isSecure = false; 
        String domain = null;
        
        // 3. 设置新 Token
        new CookieUtil().setResponse(response).setValue(jwt.createAccessToken(vo.getId().toString(), StringUtil.trimInclusive(vo.getPrivileges().toString()))).setPath("/").setAccessExp(jwt.getAccessExp() / 1000).setDomain(domain).setSecure(isSecure).setHttpOnly(true).setSameSite(E_SameSite.LAX).setAccessCookie()
                .setValue(jwt.createRefreshToken(vo.getId().toString())).setRefreshExp(jwt.getRefreshExp() / 1000).setDomain(domain).setSecure(isSecure).setSameSite(E_SameSite.STRICT).setRefreshCookie();
    }

    // 辅助方法：计算 JWT 剩余有效时间（秒）
    private long getRemainingTime(String token) {
        try {
            var claims = jwt.parseToken(token);
            long exp = claims.getExpiration().getTime();
            long now = System.currentTimeMillis();
            return Math.max(0, (exp - now) / 1000);
        } catch (Exception e) {
            return 0;
        }
    }

    // 清空双令牌（通过设置 maxAge=0 删除 Cookie）
    private void clearDoubleToken(HttpServletResponse response) {
        boolean isSecure = false;
        String domain = null;

        // 清空访问令牌
        new CookieUtil()
                .setResponse(response)
                .setValue("")
                .setPath("/")
                .setDomain(domain)
                .setSecure(isSecure)
                .setHttpOnly(true)
                .setAccessExp(0)
                .setSameSite(E_SameSite.LAX)
                .setAccessCookie();
        // 清空刷新令牌
        new CookieUtil()
                .setResponse(response)
                .setValue("")
                .setPath("/")
                .setDomain(domain)
                .setSecure(isSecure)
                .setHttpOnly(true)
                .setRefreshExp(0)
                .setSameSite(E_SameSite.STRICT)
                .setRefreshCookie();
    }

    private long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BusinessException(401, "用户未认证");
        }
        try {
            return Long.parseLong(authentication.getPrincipal().toString());
        } catch (NumberFormatException e) {
            throw new BusinessException(401, "用户认证信息无效");
        }
    }

    // ==================== Sentinel 降级处理方法 ====================

    /**
     * 登录接口 - 流控降级处理
     * 当触发限流规则时调用此方法
     */
    public Response.Stream<AuthBaseInfoVO> handleLoginBlock(LoginDTO dto, HttpServletResponse response, BlockException ex) {
        log.warn("登录接口被限流: {}", ex.getClass().getSimpleName());
        return new Response.Stream<>(429, "系统繁忙，请稍后再试（登录请求过于频繁）");
    }

    /**
     * 登录接口 - 异常降级处理
     * 当业务逻辑抛出异常时调用此方法
     */
    public Response.Stream<AuthBaseInfoVO> handleLoginFallback(LoginDTO dto, HttpServletResponse response, Throwable ex) {
        log.error("登录接口异常: {}", ex.getMessage(), ex);
        return new Response.Stream<>(500, "登录服务暂时不可用，请稍后重试");
    }

    /**
     * 刷新令牌接口 - 流控降级处理
     * 当触发限流规则时调用此方法
     */
    public Response.Stream<Object> handleRefreshBlock(HttpServletResponse response, BlockException ex) {
        log.warn("刷新令牌接口被限流: {}", ex.getClass().getSimpleName());
        return new Response.Stream<>(429, "系统繁忙，请稍后再试（刷新请求过于频繁）");
    }

    /**
     * 刷新令牌接口 - 异常降级处理
     * 当业务逻辑抛出异常时调用此方法
     */
    public Response.Stream<Object> handleRefreshFallback(HttpServletResponse response, Throwable ex) {
        log.error("刷新令牌接口异常: {}", ex.getMessage(), ex);
        return new Response.Stream<>(500, "令牌刷新服务暂时不可用，请稍后重试");
    }
}
