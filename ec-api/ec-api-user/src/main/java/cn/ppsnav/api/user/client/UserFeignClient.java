package cn.ppsnav.api.user.client;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ec-user", path = "/internal/users")
public interface UserFeignClient {

    @GetMapping("/{username}")
    Result<UserInfoDTO> getUserByUsername(@PathVariable("username") String username);
}
