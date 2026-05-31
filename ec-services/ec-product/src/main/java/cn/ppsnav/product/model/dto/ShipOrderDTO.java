package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 发货 DTO（管理员使用）
 */
@Data
@Accessors(chain = true)
@Schema(description = "发货请求")
public class ShipOrderDTO {

    @NotBlank(message = "物流单号不能为空")
    @Schema(description = "物流单号", example = "SF123456789", requiredMode = Schema.RequiredMode.REQUIRED)
    private String trackingNo;

    @NotBlank(message = "物流公司不能为空")
    @Schema(description = "物流公司", example = "顺丰速运", requiredMode = Schema.RequiredMode.REQUIRED)
    private String logisticsCompany;

    @Schema(description = "备注", example = "已打包发货")
    private String remark;
}
