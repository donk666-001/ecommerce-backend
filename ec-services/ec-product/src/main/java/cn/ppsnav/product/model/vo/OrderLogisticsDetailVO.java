package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.OrderLogisticsDetail;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 物流轨迹详情视图对象
 */
@Data
@Accessors(chain = true)
public class OrderLogisticsDetailVO {

    /**
     * 轨迹ID
     */
    private Long id;

    /**
     * 时间点
     */
    private LocalDateTime time;

    /**
     * 地点
     */
    private String location;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    public OrderLogisticsDetailVO() {
    }

    public OrderLogisticsDetailVO(OrderLogisticsDetail detail) {
        this.id = detail.getId();
        this.time = detail.getTime();
        this.location = detail.getLocation();
        this.description = detail.getDescription();
        this.createdAt = detail.getCreatedAt();
    }
}
