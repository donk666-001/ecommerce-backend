package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 客服工作台 - 排队客户VO
 */
@Data
@Schema(description = "排队客户")
public class QueuedCustomerVO {

    @Schema(description = "会话ID")
    private Long sessionId;

    @Schema(description = "排队号")
    private Integer queueNum;

    @Schema(description = "客户姓名")
    private String custName;

    @Schema(description = "来源描述")
    private String source;

    @Schema(description = "来源类型：product/order")
    private String sourceTag;

    @Schema(description = "首条消息")
    private String firstMsg;

    @Schema(description = "等待时长")
    private String waitTime;

    @Schema(description = "职能类型：presale/aftersale")
    private String roleType;
}
