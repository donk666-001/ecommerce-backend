package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.OrderRefund;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款信息视图对象
 */
@Data
@Accessors(chain = true)
public class OrderRefundVO {

    /**
     * 退款ID
     */
    private Long id;

    /**
     * 退款单号
     */
    private String refundNo;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 退款类型：1=仅退款, 2=退货退款
     */
    private Integer refundType;

    /**
     * 退款金额
     */
    private BigDecimal refundAmount;

    /**
     * 退款原因
     */
    private String reason;

    /**
     * 退款说明
     */
    private String description;

    /**
     * 退款状态：0=申请中, 1=审核通过, 2=退款中, 3=已完成, 4=已拒绝
     */
    private Integer status;

    /**
     * 审核人ID
     */
    private Long auditorId;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核备注
     */
    private String auditRemark;

    /**
     * 退款完成时间
     */
    private LocalDateTime completeTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    public OrderRefundVO() {
    }

    public OrderRefundVO(OrderRefund refund) {
        this.id = refund.getId();
        this.refundNo = refund.getRefundNo();
        this.orderId = refund.getOrderId();
        this.userId = refund.getUserId();
        this.refundType = refund.getRefundType();
        this.refundAmount = refund.getRefundAmount();
        this.reason = refund.getReason();
        this.description = refund.getDescription();
        this.status = refund.getStatus();
        this.auditorId = refund.getAuditorId();
        this.auditTime = refund.getAuditTime();
        this.auditRemark = refund.getAuditRemark();
        this.completeTime = refund.getCompleteTime();
        this.createdAt = refund.getCreatedAt();
        this.updatedAt = refund.getUpdatedAt();
    }
}
