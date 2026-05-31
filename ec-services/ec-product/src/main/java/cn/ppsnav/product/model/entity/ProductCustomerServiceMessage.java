package cn.ppsnav.product.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 商品客服消息实体
 */
@Data
@Entity
@Table(name = "product_customer_service_message")
@TableName("product_customer_service_message")
public class ProductCustomerServiceMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 会话ID */
    @Column(name = "session_id", nullable = false)
    @TableField("session_id")
    private Long sessionId;

    /** 发送方类型：user / customer_service / system */
    @Column(name = "sender_type", nullable = false, length = 20)
    @TableField("sender_type")
    private String senderType;

    /** 发送方ID（customer_service/system时为null） */
    @Column(name = "sender_id")
    @TableField("sender_id")
    private Long senderId;

    /** 内容类型：text / system_event */
    @Column(name = "content_type", nullable = false, length = 20)
    @TableField("content_type")
    private String contentType = "text";

    /** 消息内容 */
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 创建时间 */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
