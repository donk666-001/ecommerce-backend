package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 客服工作台 - 同事信息VO
 */
@Data
@Schema(description = "客服同事信息")
public class AgentColleagueVO {

    @Schema(description = "客服表ID")
    private Long id;

    @Schema(description = "关联用户ID")
    private Long userId;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "职能：presale/aftersale")
    private String role;

    @Schema(description = "状态：online/break/off")
    private String status;

    @Schema(description = "当前接待数")
    private Integer currentLoad;

    @Schema(description = "最大接待数")
    private Integer maxLoad;

    @Schema(description = "今日已接待")
    private Integer todayServed;
}
