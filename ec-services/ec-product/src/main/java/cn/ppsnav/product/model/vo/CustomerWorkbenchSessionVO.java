package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 客服工作台 - 会话详情VO（给客服查看）
 */
@Data
@Schema(description = "客服会话详情")
public class CustomerWorkbenchSessionVO {

    @Schema(description = "会话ID")
    private String id;

    @Schema(description = "客户ID")
    private Long custId;

    @Schema(description = "客户姓名")
    private String custName;

    @Schema(description = "客户头像")
    private String avatar;

    @Schema(description = "来源描述")
    private String source;

    @Schema(description = "来源类型：product/order/general")
    private String sourceTag;

    @Schema(description = "会话开始时间")
    private LocalDateTime startedAt;

    @Schema(description = "未读消息数")
    private Integer unread;

    @Schema(description = "最后一条消息")
    private String lastMsg;

    @Schema(description = "客户标签")
    private List<String> custTags;

    @Schema(description = "客户城市")
    private String custCity;

    @Schema(description = "注册时间")
    private String custReg;

    @Schema(description = "累计消费")
    private String custSpent;

    @Schema(description = "订单数量")
    private Integer custOrderCount;

    @Schema(description = "购物车商品")
    private List<CartItemVO> custCart;

    @Schema(description = "购物车总额")
    private Double cartTotal;

    @Schema(description = "消息列表")
    private List<CustomerWorkbenchMessageVO> messages;

    @Data
    @Schema(description = "购物车商品项")
    public static class CartItemVO {
        @Schema(description = "商品名称")
        private String name;

        @Schema(description = "图标")
        private String icon;

        @Schema(description = "数量")
        private Integer qty;

        @Schema(description = "价格")
        private Double price;
    }
}
