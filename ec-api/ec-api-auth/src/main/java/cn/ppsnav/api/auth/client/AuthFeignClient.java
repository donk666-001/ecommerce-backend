package cn.ppsnav.api.auth.client;

import cn.ppsnav.api.auth.dto.LoginRequestDTO;
import cn.ppsnav.api.auth.dto.TokenResponseDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ec-auth", path = "/auth")
public interface AuthFeignClient {

    @PostMapping("/login")
    Result<TokenResponseDTO> login(@RequestBody LoginRequestDTO loginRequest);
}