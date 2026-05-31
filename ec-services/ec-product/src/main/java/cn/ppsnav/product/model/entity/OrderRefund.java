package cn.ppsnav.product.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款申请实体类
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "order_refund", indexes = {
        @Index(name = "idx_order_id", columnList = "order_id"),
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_refund_no", columnList = "refund_no", unique = true),
        @Index(name = "idx_status", columnList = "status")
})
@TableName("order_refund")
public class OrderRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 退款单号
     */
    @Column(name = "refund_no", nullable = false, unique = true, length = 50)
    private String refundNo;

    /**
     * 订单ID
     */
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /**
     * 用户ID
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 退款类型：1=仅退款, 2=退货退款
     */
    @Column(name = "refund_type", nullable = false)
    private Integer refundType;

    /**
     * 退款金额
     */
    @Column(name = "refund_amount", precision = 10, scale = 2, nullable = false)
    private BigDecimal refundAmount;

    /**
     * 退款原因
     */
    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    /**
     * 退款说明/凭证（图片URL或描述）
     */
    @Column(name = "description", length = 1000)
    private String description;

    /**
     * 退款状态：0=申请中, 1=审核通过, 2=退款中, 3=已完成, 4=已拒绝
     */
    @Column(name = "status", nullable = false)
    private Integer status = 0;

    /**
     * 审核人ID（管理员ID）
     */
    @Column(name = "auditor_id")
    private Long auditorId;

    /**
     * 审核时间
     */
    @Column(name = "audit_time")
    private LocalDateTime auditTime;

    /**
     * 审核备注
     */
    @Column(name = "audit_remark", length = 500)
    private String auditRemark;

    /**
     * 退款完成时间
     */
    @Column(name = "complete_time")
    private LocalDateTime completeTime;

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
