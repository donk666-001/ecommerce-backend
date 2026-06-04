package cn.ppsnav.api.user.client;

import cn.ppsnav.api.user.client.fallback.UserFeignClientFallbackConfiguration;
import cn.ppsnav.api.user.client.fallback.UserFeignClientFallbackFactory;
import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(
        name = "ec-user",
        path = "/internal/users",
        fallbackFactory = UserFeignClientFallbackFactory.class,
        configuration = UserFeignClientFallbackConfiguration.class
)
public interface UserFeignClient {

    @GetMapping("/{username}")
    Result<UserInfoDTO> getUserByUsername(@PathVariable("username") String username);

    /**
     * 升级用户权限码（普通用户 300 → 认证专家 200），由 ec-expert 签约后调用
     */
    @PutMapping("/{userId}/privileges")
    Result<Void> updatePrivileges(@PathVariable("userId") Long userId,
                                  @RequestBody UpdatePrivilegesDTO dto);

    /**
     * 根据 ID 查询用户基础信息（供 ec-consult 组装队列患者昵称）
     */
    @GetMapping("/by-id/{userId}")
    Result<UserInfoDTO> getUserById(@PathVariable("userId") Long userId);

    /**
     * 根据角色码查询用户列表（供 ec-product 启动时同步客服资料）
     */
    @GetMapping("/by-role/{roleCode}")
    Result<List<UserInfoDTO>> getUsersByRoleCode(@PathVariable("roleCode") int roleCode);
}
