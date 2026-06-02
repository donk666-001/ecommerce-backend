package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家消息表。
 * 原始消息永久保留，L2 摘要压缩器不得删除此表数据。
 */
@Data
@Entity
@Table(name = "ai_butler_message", indexes = {
        @Index(name = "idx_abm_session_id", columnList = "session_id,id"),
        @Index(name = "idx_abm_request_id", columnList = "request_id")
})
@TableName("ai_butler_message")
public class AiButlerMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 会话 ID */
    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    /** 客户端请求 ID（UUID） */
    @Column(name = "request_id", length = 64)
    private String requestId;

    /** 消息角色：USER / ASSISTANT / SYSTEM */
    @Column(name = "role", nullable = false, length = 20)
    private String role;

    /**
     * 消息内容类型：
     * TEXT / SLEEP_ANALYSIS / WELLNESS_PLAN / HANDOFF / ERROR
     */
    @Column(name = "content_type", nullable = false, length = 30)
    private String contentType = "TEXT";

    /**
     * 消息状态：
     * GENERATING / COMPLETED / INTERRUPTED / FAILED
     */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "GENERATING";

    /** 最终纯文本内容 */
    @Lob
    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    /** 卡片、引用、操作等结构化数据（JSON） */
    @Lob
    @Column(name = "structured_json", columnDefinition = "LONGTEXT")
    private String structuredJson;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
