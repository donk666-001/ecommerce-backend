package cn.ppsnav.expert.model.dto;

import cn.ppsnav.expert.model.enums.RoleType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交专家认证申请请求体
 */
@Data
public class SubmitApplicationRequest {

    @NotNull(message = "入驻角色类型不能为空")
    @Schema(description = "入驻角色类型", example = "DOCTOR")
    private RoleType roleType;

    @NotBlank(message = "真实姓名不能为空")
    @Size(min = 2, max = 20, message = "真实姓名需 2-20 个字符")
    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @NotBlank(message = "个人简介不能为空")
    @Size(min = 10, max = 500, message = "个人简介需 10-500 个字符")
    @Schema(description = "个人简介", example = "从事中医临床 20 年...")
    private String bio;

    @NotEmpty(message = "至少需要上传一个认证附件")
    @Schema(description = "认证附件列表（含必填和可选项）")
    private List<AttachmentDTO> attachments;
}
