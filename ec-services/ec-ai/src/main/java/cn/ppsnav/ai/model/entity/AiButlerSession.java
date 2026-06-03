package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家会话表。
 * 一个用户可以创建多个会话，每个会话独立维护消息历史和摘要。
 */
@Data
@Entity
@Table(name = "ai_butler_session", indexes = {
        @Index(name = "idx_abs_user_last_message", columnList = "user_id,last_message_at")
})
@TableName("ai_butler_session")
public class AiButlerSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 会话所属用户 */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 会话标题（默认取首条用户消息摘要） */
    @Column(name = "title", length = 100)
    private String title;

    /** 会话状态：ACTIVE / ARCHIVED */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    /** 最近消息时间 */
    @Column(name = "last_message_at")
    private LocalDateTime lastMessageAt;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
