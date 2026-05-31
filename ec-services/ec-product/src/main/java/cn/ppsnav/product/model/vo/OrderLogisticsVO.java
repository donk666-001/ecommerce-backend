package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.OrderLogistics;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 物流信息视图对象
 */
@Data
@Accessors(chain = true)
public class OrderLogisticsVO {

    /**
     * 物流ID
     */
    private Long id;

    /**
     * 订单ID
     */
    private Long orderId;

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
     * 当前位置
     */
    private String currentLocation;

    /**
     * 备注
     */
    private String remark;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 物流轨迹详情列表
     */
    private java.util.List<OrderLogisticsDetailVO> details;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    public OrderLogisticsVO() {
    }

    public OrderLogisticsVO(OrderLogistics logistics) {
        this.id = logistics.getId();
        this.orderId = logistics.getOrderId();
        this.trackingNo = logistics.getTrackingNo();
        this.logisticsCompany = logistics.getLogisticsCompany();
        this.status = logistics.getStatus();
        this.currentLocation = logistics.getCurrentLocation();
        this.remark = logistics.getRemark();
        this.operatorId = logistics.getOperatorId();
        this.createdAt = logistics.getCreatedAt();
        this.updatedAt = logistics.getUpdatedAt();
    }
}
