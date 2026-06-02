package cn.ppsnav.product.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物流事件消息 DTO
 * 用于在 RabbitMQ 中传递物流追踪相关事件
 */
@Data
@Accessors(chain = true)
public class LogisticsEventMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 物流ID
     */
    private Long logisticsId;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 物流单号
     */
    private String trackingNo;

    /**
     * 物流公司
     */
    private String logisticsCompany;

    /**
     * 物流状态：0=待发货, 1=已发货, 2=运输中, 3=已签收
     */
    private Integer status;

    /**
     * 当前位置/网点
     */
    private String currentLocation;

    /**
     * 事件类型：update=更新, signed=签收
     */
    private String eventType;

    /**
     * 事件发生时间
     */
    private LocalDateTime eventTime;

    /**
     * 备注信息
     */
    private String remark;
}
