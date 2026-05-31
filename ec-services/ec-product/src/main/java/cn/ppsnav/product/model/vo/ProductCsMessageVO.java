package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品客服消息VO
 */
@Data
@Schema(description = "商品客服消息")
public class ProductCsMessageVO {

    @Schema(description = "消息ID")
    private Long id;

    @Schema(description = "发送方类型：user / customer_service / system")
    private String senderType;

    @Schema(description = "内容类型：text / system_event")
    private String contentType;

    @Schema(description = "消息内容")
    private String content;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
