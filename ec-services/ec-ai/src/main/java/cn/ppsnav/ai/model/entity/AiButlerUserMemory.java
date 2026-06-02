package cn.ppsnav.ai.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AI 管家 L3 长期用户记忆表。
 * 首期只读不写；只允许 USER_EXPLICIT / USER_CONFIRMED 来源写入。
 * 模型推断出的候选记忆不得直接落库。
 */
@Data
@Entity
@Table(name = "ai_butler_user_memory", indexes = {
        @Index(name = "idx_abum_user_status", columnList = "user_id,status")
})
@TableName("ai_butler_user_memory")
public class AiButlerUserMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 用户 ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 记忆类型：PREFERENCE / GOAL / HABIT / AVOIDANCE
     * 禁止写入体质推断、疾病描述、经期或睡眠原始数据
     */
    @Column(name = "memory_type", nullable = false, length = 20)
    private String memoryType;

    /** 长期记忆内容（最多 500 字） */
    @Column(name = "content", nullable = false, length = 500)
    private String content;

    /**
     * 来源：USER_EXPLICIT（用户明确说"记住..."）
     *       USER_CONFIRMED（用户对模型候选确认后写入）
     */
    @Column(name = "source", nullable = false, length = 30)
    private String source;

    /** 记忆状态：ACTIVE / DELETED */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
