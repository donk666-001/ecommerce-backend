package cn.ppsnav.api.user.dto;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class UserInfoDTO {

    private Long id;
    private String username;
    private String password;  // BCrypt 哈希值，仅内部服务调用使用
    private String role;      // ROLE_USER / ROLE_EXPERT / ROLE_ADMIN
    private Integer status;   // 0=正常, 1=禁用
    private String email;
    private String nickname;
}