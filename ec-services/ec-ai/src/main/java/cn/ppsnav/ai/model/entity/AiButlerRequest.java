package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家请求表。
 * 用于幂等控制和 SSE 事件重放索引。
 * 同一 requestId 只允许一次有效生成。
 */
@Data
@Entity
@Table(name = "ai_butler_request", indexes = {
        @Index(name = "idx_abr_session_status", columnList = "session_id,status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_abr_request_id", columnNames = {"request_id"})
})
@TableName("ai_butler_request")
public class AiButlerRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 客户端生成的 UUID，全局唯一 */
    @Column(name = "request_id", nullable = false, length = 64, unique = true)
    private String requestId;

    /** 会话 ID */
    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    /** 当前用户 */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 请求状态：
     * RUNNING / COMPLETED / INTERRUPTED / FAILED / CANCELLED
     */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "RUNNING";

    /** 最后已持久化的 SSE 事件序号 */
    @Column(name = "last_event_seq")
    private Long lastEventSeq = 0L;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
