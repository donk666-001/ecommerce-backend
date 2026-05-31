package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品客服会话列表项VO
 */
@Data
@Schema(description = "商品客服会话列表项")
public class ProductCsSessionListItemVO {

    @Schema(description = "会话ID")
    private Long id;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品图片")
    private String productImage;

    @Schema(description = "会话状态")
    private String status;

    @Schema(description = "最后一条消息时间")
    private LocalDateTime lastMessageAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
