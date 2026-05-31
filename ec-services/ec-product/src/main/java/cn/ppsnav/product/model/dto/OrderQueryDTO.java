package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 订单查询条件 DTO
 */
@Data
@Accessors(chain = true)
@Schema(description = "订单查询条件")
public class OrderQueryDTO {

    @Schema(description = "订单状态筛选：0=待付款, 1=已付款, 2=已发货, 3=已完成, 4=已取消", example = "0")
    private Integer status;

    @Schema(description = "页码", example = "1", defaultValue = "1")
    private Integer page = 1;

    @Schema(description = "每页条数", example = "10", defaultValue = "10")
    private Integer size = 10;
}
