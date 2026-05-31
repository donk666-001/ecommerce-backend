package cn.ppsnav.product.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 物流轨迹实体类
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "order_logistics", indexes = {
        @Index(name = "idx_order_id", columnList = "order_id"),
        @Index(name = "idx_tracking_no", columnList = "tracking_no")
})
@TableName("order_logistics")
public class OrderLogistics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 订单ID
     */
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /**
     * 物流单号
     */
    @Column(name = "tracking_no", nullable = false, length = 100)
    private String trackingNo;

    /**
     * 物流公司
     */
    @Column(name = "logistics_company", nullable = false, length = 100)
    private String logisticsCompany;

    /**
     * 物流状态：0=待发货, 1=已发货, 2=运输中, 3=已签收
     */
    @Column(name = "status", nullable = false)
    private Integer status = 0;

    /**
     * 当前位置/网点
     */
    @Column(name = "current_location", length = 200)
    private String currentLocation;

    /**
     * 物流备注
     */
    @Column(name = "remark", length = 500)
    private String remark;

    /**
     * 操作人ID（管理员ID）
     */
    @Column(name = "operator_id")
    private Long operatorId;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 删除时间（软删除）
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
