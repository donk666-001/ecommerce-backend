package cn.ppsnav.payment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "payment_order", indexes = {
        @Index(name = "uk_payment_order_out_trade_no", columnList = "out_trade_no", unique = true),
        @Index(name = "idx_payment_order_business_order_no", columnList = "business_order_no"),
        @Index(name = "idx_payment_order_pay_status", columnList = "pay_status")
})
@EntityListeners(AuditingEntityListener.class)
@TableName("payment_order")
public class PaymentOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 业务订单号
     */
    @Column(name = "business_order_no", nullable = false, length = 64)
    private String businessOrderNo;

    /**
     * 支付宝交易号
     */
    @Column(name = "alipay_trade_no", length = 64)
    private String alipayTradeNo;

    /**
     * 支付宝商户订单号
     */
    @Column(name = "out_trade_no", nullable = false, unique = true, length = 64)
    private String outTradeNo;

    /**
     * 支付金额，单位分
     */
    @Column(name = "total_amount_fen", nullable = false, precision = 18, scale = 0)
    private Long totalAmountFen;

    /**
     * 订单标题
     */
    @Column(name = "subject", nullable = false, length = 256)
    private String subject;

    /**
     * 订单描述
     */
    @Column(name = "body", length = 512)
    private String body;

    /**
     * 支付状态：0-待支付 1-支付中 2-已支付 3-已关闭 4-已退款
     */
    @Column(name = "pay_status", nullable = false)
    private Integer payStatus;

    /**
     * 支付方式：ALIPAY
     */
    @Column(name = "pay_method", nullable = false, length = 32)
    private String payMethod;

    /**
     * 支付时间
     */
    @Column(name = "pay_time")
    private LocalDateTime payTime;

    /**
     * 退款时间
     */
    @Column(name = "refund_time")
    private LocalDateTime refundTime;

    /**
     * 回调原文/回调流水
     */
    @Column(name = "notify_payload", columnDefinition = "TEXT")
    private String notifyPayload;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @UpdateTimestamp
    @Column(name = "deleted_at")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.payStatus == null) {
            this.payStatus = 0;
        }
        if (this.payMethod == null) {
            this.payMethod = "ALIPAY";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
