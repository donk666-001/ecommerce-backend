package cn.ppsnav.api.user.client.fallback;

import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collections;
import java.util.List;

public class UserFeignClientFallbackFactory implements FallbackFactory<UserFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(UserFeignClientFallbackFactory.class);

    @Override
    public UserFeignClient create(Throwable cause) {
        return new UserFeignClient() {
            @Override
            public Result<UserInfoDTO> getUserByUsername(String username) {
                log.warn("[SentinelFallback] ec-user by-username unavailable, username={}", username, cause);
                return Result.failed(503, "用户服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<Void> updatePrivileges(Long userId, UpdatePrivilegesDTO dto) {
                log.warn("[SentinelFallback] ec-user privileges unavailable, userId={}", userId, cause);
                return Result.failed(503, "用户权限服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<UserInfoDTO> getUserById(Long userId) {
                log.warn("[SentinelFallback] ec-user by-id unavailable, userId={}", userId, cause);
                return Result.success(new UserInfoDTO()
                        .setId(userId)
                        .setNickname(userId == null ? "用户" : "用户" + userId)
                        .setStatus(0));
            }

            @Override
            public Result<List<UserInfoDTO>> getUsersByRoleCode(int roleCode) {
                log.warn("[SentinelFallback] ec-user by-role unavailable, roleCode={}", roleCode, cause);
                return Result.failed(503, "用户服务暂时不可用，请稍后重试");
            }
        };
    }
}
