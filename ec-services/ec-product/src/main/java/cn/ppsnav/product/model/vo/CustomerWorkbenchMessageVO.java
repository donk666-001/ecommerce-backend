package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客服工作台 - 消息VO
 */
@Data
@Schema(description = "客服消息")
public class CustomerWorkbenchMessageVO {

    @Schema(description = "发送方：sys/customer/me")
    private String from;

    @Schema(description = "消息文本")
    private String text;

    @Schema(description = "时间")
    private String time;

    @Schema(description = "类型：product/order")
    private String type;

    @Schema(description = "元数据")
    private MessageMeta meta;

    @Data
    @Schema(description = "消息元数据")
    public static class MessageMeta {
        @Schema(description = "图标")
        private String icon;

        @Schema(description = "描述")
        private String desc;

        @Schema(description = "价格")
        private Double price;

        @Schema(description = "状态")
        private String status;

        @Schema(description = "金额")
        private Double amount;
    }
}
