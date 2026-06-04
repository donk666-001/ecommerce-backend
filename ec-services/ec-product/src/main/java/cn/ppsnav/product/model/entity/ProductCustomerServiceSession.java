package cn.ppsnav.product.model.entity;

import cn.ppsnav.product.model.enums.ProductCsSessionStatus;
import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 商品客服会话实体（用户对商品的咨询会话）
 */
@Data
@Entity
@Table(name = "product_customer_service_session")
@TableName("product_customer_service_session")
public class ProductCustomerServiceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 用户ID */
    @Column(name = "user_id", nullable = false)
    @TableField("user_id")
    private Long userId;

    /** 商品ID */
    @Column(name = "product_id", nullable = false)
    @TableField("product_id")
    private Long productId;

    /** 会话状态 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductCsSessionStatus status = ProductCsSessionStatus.WAITING;

    /** 最后一条消息时间 */
    @Column(name = "last_message_at")
    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;

    /** 接待该会话的客服ID（WAITING 状态时为 null，客服接入后写入） */
    @Column(name = "agent_id")
    @TableField("agent_id")
    private Long agentId;

    /** 关闭方：user / customer_service / system */
    @Column(name = "closed_by", length = 20)
    @TableField("closed_by")
    private String closedBy;

    /** 关闭时间 */
    @Column(name = "closed_at")
    @TableField("closed_at")
    private LocalDateTime closedAt;

    /** 创建时间 */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
