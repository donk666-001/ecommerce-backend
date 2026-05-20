package cn.ppsnav.auth.service;

import cn.ppsnav.api.auth.dto.LoginRequestDTO;
import cn.ppsnav.api.auth.dto.TokenResponseDTO;

public interface AuthService {

    TokenResponseDTO login(LoginRequestDTO request);
}
