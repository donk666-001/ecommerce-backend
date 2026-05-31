package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 退款审核 DTO（管理员使用）
 */
@Data
@Accessors(chain = true)
@Schema(description = "退款审核请求")
public class RefundAuditDTO {

    @NotNull(message = "审核结果不能为空")
    @Schema(description = "是否通过：true=通过, false=拒绝", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean approved;

    @Schema(description = "审核备注", example = "同意退款")
    private String remark;
}
