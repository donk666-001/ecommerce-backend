package cn.ppsnav.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRegisterDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度为 3-20 位")
    @Schema(description = "用户名，长度 3-20 位", example = "user_test1")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度为 6-32 位")
    @Schema(description = "密码，长度 6-32 位", example = "123456")
    private String password;

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Schema(description = "邮箱地址", example = "user_test1@example.com")
    private String email;

    @Schema(description = "昵称（可选）", example = "测试用户1")
    private String nickname;

    /** 性别：0-未知，1-男，2-女（可选，不传默认 0） */
    @Schema(description = "性别：0-未知，1-男，2-女", example = "1")
    private Integer gender;
}