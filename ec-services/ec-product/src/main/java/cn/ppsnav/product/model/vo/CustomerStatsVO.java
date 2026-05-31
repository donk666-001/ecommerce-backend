package cn.ppsnav.product.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 客服工作台 - 统计数据VO
 */
@Data
@Schema(description = "客服统计数据")
public class CustomerStatsVO {

    @Schema(description = "当前接待数")
    private Integer currentSessions;

    @Schema(description = "最大接待数")
    private Integer maxSessions;

    @Schema(description = "排队数")
    private Integer queueCount;

    @Schema(description = "今日已接待")
    private Integer todayServed;

    @Schema(description = "今日消息数")
    private Integer todayMessages;

    @Schema(description = "平均首响时间（秒）")
    private BigDecimal avgFirstResponse;
}
