package cn.ppsnav.expert.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理员审核认证申请请求体
 */
@Data
public class AdminReviewRequest {

    @NotBlank
    @Schema(description = "审核操作：APPROVE（通过）或 REJECT（驳回）", example = "APPROVE")
    private String action;

    @Schema(description = "驳回原因（action=REJECT 时必填）", example = "证件图片不清晰")
    private String rejectReason;

    @Schema(description = "驳回建议（可选）", example = "请重新上传高清扫描件")
    private String rejectSuggestion;
}
