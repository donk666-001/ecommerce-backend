package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 订单创建 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "订单创建请求")
public class CreateOrderDTO {

    @NotNull(message = "购物车项ID列表不能为空")
    @Schema(description = "购物车项ID列表", example = "[1, 2, 3]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> cartIds;

    @NotBlank(message = "收货人姓名不能为空")
    @Schema(description = "收货人姓名", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String receiverName;

    @NotBlank(message = "收货人电话不能为空")
    @Schema(description = "收货人电话", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String receiverPhone;

    @NotBlank(message = "收货地址不能为空")
    @Schema(description = "收货地址", example = "北京市朝阳区xxx街道xxx号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String receiverAddress;

    @Schema(description = "订单备注", example = "请尽快发货")
    private String remark;
}
