package cn.ppsnav.api.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponseDTO {

    private String accessToken;
    private String tokenType;
    private Long expiresIn;

    public static TokenResponseDTO of(String accessToken, long expiresIn) {
        return new TokenResponseDTO(accessToken, "Bearer", expiresIn);
    }
}