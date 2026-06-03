package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家 L2 会话摘要表（每个会话一条记录）。
 * 使用 summary_version 乐观锁防止并发更新覆盖。
 */
@Data
@Entity
@Table(name = "ai_butler_session_memory", uniqueConstraints = {
        @UniqueConstraint(name = "uk_absm_session_id", columnNames = {"session_id"})
})
@TableName("ai_butler_session_memory")
public class AiButlerSessionMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 会话 ID（唯一） */
    @Column(name = "session_id", nullable = false, unique = true)
    private Long sessionId;

    /** 结构化滚动摘要 JSON */
    @Lob
    @Column(name = "summary_json", columnDefinition = "LONGTEXT")
    private String summaryJson;

    /** 已压缩到的最大消息 ID */
    @Column(name = "covered_message_id")
    private Long coveredMessageId;

    /** 乐观锁版本号（MyBatis-Plus @Version 用于乐观锁） */
    @Version
    @Column(name = "summary_version", nullable = false)
    private Long summaryVersion = 0L;

    /** 累计压缩消息数 */
    @Column(name = "compressed_message_count", nullable = false)
    private Integer compressedMessageCount = 0;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
