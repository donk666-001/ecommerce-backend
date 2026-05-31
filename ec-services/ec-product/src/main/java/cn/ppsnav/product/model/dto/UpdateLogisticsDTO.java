package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 更新物流轨迹 DTO（管理员使用）
 */
@Data
@Accessors(chain = true)
@Schema(description = "更新物流轨迹请求")
public class UpdateLogisticsDTO {

    @NotNull(message = "物流状态不能为空")
    @Schema(description = "物流状态：0=待发货, 1=已发货, 2=运输中, 3=已签收", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    @Schema(description = "当前位置", example = "北京市朝阳区转运中心")
    private String currentLocation;

    @NotBlank(message = "轨迹描述不能为空")
    @Schema(description = "轨迹描述", example = "快件已到达北京转运中心", requiredMode = Schema.RequiredMode.REQUIRED)
    private String description;

    @Schema(description = "时间点（不填则使用当前时间）")
    private LocalDateTime time;
}
