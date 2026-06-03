package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家 SSE 流事件持久化表。
 * 先落库后推送，支持断线重放。
 * 已完成请求的事件保留 24h 后清理；消息本身长期保留。
 */
@Data
@Entity
@Table(name = "ai_butler_stream_event", indexes = {
        @Index(name = "idx_abse_created_at", columnList = "created_at")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_abse_request_seq", columnNames = {"request_id", "event_seq"})
})
@TableName("ai_butler_stream_event")
public class AiButlerStreamEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 请求 ID */
    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    /** 单请求内单调递增序号（用于重放定位） */
    @Column(name = "event_seq", nullable = false)
    private Long eventSeq;

    /** SSE 事件类型（见 spec 10.1） */
    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    /** 事件 JSON 数据 */
    @Lob
    @Column(name = "data_json", nullable = false, columnDefinition = "LONGTEXT")
    private String dataJson;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
