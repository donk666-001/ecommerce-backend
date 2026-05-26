package cn.ppsnav.consult.model.entity;

import cn.ppsnav.consult.model.enums.SessionStatus;
import cn.ppsnav.consult.model.vo.AiSummary;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * 咨询会话实体（一人一话：user_id + expert_id 唯一）
 */
@Data
@Entity
@Table(name = "consult_session",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_expert", columnNames = {"user_id", "expert_id"}))
@TableName(value = "consult_session", autoResultMap = true)
public class ConsultSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    @TableField("user_id")
    private Long userId;

    @Column(name = "expert_id", nullable = false)
    @TableField("expert_id")
    private Long expertId;

    /** 会话状态 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status = SessionStatus.AI_CHATTING;

    /** AI 预问诊小结（转人工时生成，JSON 存储） */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_summary", columnDefinition = "json")
    @TableField(value = "ai_summary", typeHandler = JacksonTypeHandler.class)
    private AiSummary aiSummary;

    @Column(name = "last_message_at")
    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;

    /** 关闭方：user / expert / system */
    @Column(name = "closed_by", length = 10)
    @TableField("closed_by")
    private String closedBy;

    @Column(name = "closed_at")
    @TableField("closed_at")
    private LocalDateTime closedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField("created_at")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
