package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 客服工作台 - 历史会话VO
 */
@Data
@Schema(description = "历史会话")
public class HistorySessionVO {

    @Schema(description = "会话ID")
    private String sessionId;

    @Schema(description = "客户姓名")
    private String custName;

    @Schema(description = "客服姓名")
    private String agentName;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "时长")
    private String duration;

    @Schema(description = "消息数")
    private Integer msgCount;

    @Schema(description = "评价")
    private String rating;

    @Schema(description = "结束原因：manual/transfer/timeout")
    private String endReason;
}
