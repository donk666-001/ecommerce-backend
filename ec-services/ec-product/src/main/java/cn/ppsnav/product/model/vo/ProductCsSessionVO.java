package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.enums.ProductCsSessionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品客服会话详情VO
 */
@Data
@Schema(description = "商品客服会话详情")
public class ProductCsSessionVO {

    @Schema(description = "会话ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品图片")
    private String productImage;

    @Schema(description = "会话状态")
    private ProductCsSessionStatus status;

    @Schema(description = "最后一条消息时间")
    private LocalDateTime lastMessageAt;

    @Schema(description = "最近50条消息")
    private Object messages;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
