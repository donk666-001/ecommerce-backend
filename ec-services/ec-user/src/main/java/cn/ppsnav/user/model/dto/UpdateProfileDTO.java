package cn.ppsnav.user.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 更新个人资料请求 DTO（null 字段不更新）
 */
@Data
public class UpdateProfileDTO {

    /** 昵称（可选，null 表示不更新） */
    @Schema(description = "昵称", example = "张三")
    private String nickname;

    /** 性别：0-未知，1-男，2-女（可选，null 表示不更新） */
    @Schema(description = "性别：0-未知，1-男，2-女", example = "1")
    private Integer gender;

    /** 邮箱（可选，null 表示不更新） */
    @Schema(description = "邮箱", example = "zhangsan@example.com")
    private String email;

    /** 手机号（可选，null 表示不更新；空字符串表示清空手机号） */
    @Schema(description = "手机号", example = "13800138000")
    private String phone;
}
