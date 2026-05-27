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

    @NotNull
    @Schema(description = "入驻角色类型", example = "DOCTOR")
    private RoleType roleType;

    @NotBlank
    @Size(min = 2, max = 20)
    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @NotBlank
    @Size(min = 10, max = 500)
    @Schema(description = "个人简介", example = "从事中医临床 20 年...")
    private String bio;

    @NotEmpty
    @Schema(description = "认证附件列表（含必填和可选项）")
    private List<AttachmentDTO> attachments;
}
