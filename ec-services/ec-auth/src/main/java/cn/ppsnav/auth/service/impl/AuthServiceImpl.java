package cn.ppsnav.auth.service.impl;

import cn.ppsnav.api.auth.dto.LoginRequestDTO;
import cn.ppsnav.api.auth.dto.TokenResponseDTO;
import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.auth.config.JwtProperties;
import cn.ppsnav.auth.service.AuthService;
import cn.ppsnav.common.core.enums.ResponseCode;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.security.jwt.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 认证服务实现类，处理用户登录和 Token 签发
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** ec-user Feign 客户端，用于查询用户信息 */
    private final UserFeignClient userFeignClient;

    /** JWT 工具类，用于签发 Token */
    private final JwtUtil jwtUtil;

    /** JWT 配置（secret、有效期等） */
    private final JwtProperties jwtProperties;

    /** 密码加密器，用于校验登录密码 */
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 用户登录：校验用户名密码 → 签发双 Token
     *
     * @param request 登录请求（username + password）
     * @return 包含访问令牌和刷新令牌的响应对象
     */
    @Override
    public TokenResponseDTO login(LoginRequestDTO request) {
        // 1. 通过 Feign 查询 ec-user 获取用户信息
        Result<UserInfoDTO> result = userFeignClient.getUserByUsername(request.getUsername());
        if (!result.isSuccess() || result.getData() == null) {
            throw new BusinessException(ResponseCode.PASSWORD_ERROR);
        }

        UserInfoDTO user = result.getData();
        log.info("用户 [{}] 尝试登录", user.getUsername());

        // 2. 校验账号状态（status=1 表示正常，非1则为禁用或锁定）
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new BusinessException(ResponseCode.USER_DISABLED);
        }

        // 3. 校验密码（BCrypt 比对）
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResponseCode.PASSWORD_ERROR);
        }

        // 4. 签发访问令牌（短有效期）和刷新令牌（长有效期）
        String accessToken = jwtUtil.generateToken(user.getId(), user.getRole(), jwtProperties.getAccessExp());
        String refreshToken = jwtUtil.generateToken(user.getId(), user.getRole(), jwtProperties.getRefreshExp());
        log.info("用户 [{}] 登录成功，Token 签发完毕", user.getUsername());

        return TokenResponseDTO.of(accessToken, refreshToken, jwtProperties.getAccessExp());
    }
}