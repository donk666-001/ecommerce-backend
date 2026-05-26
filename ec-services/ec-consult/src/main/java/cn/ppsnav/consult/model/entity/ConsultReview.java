package cn.ppsnav.consult.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 咨询评价实体（每个会话最多一条）
 */
@Data
@Entity
@Table(name = "consult_review",
        uniqueConstraints = @UniqueConstraint(name = "uk_session", columnNames = "session_id"))
@TableName(value = "consult_review", autoResultMap = true)
public class ConsultReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "session_id", nullable = false)
    @TableField("session_id")
    private Long sessionId;

    @Column(name = "user_id", nullable = false)
    @TableField("user_id")
    private Long userId;

    @Column(name = "expert_id", nullable = false)
    @TableField("expert_id")
    private Long expertId;

    /** 评分 1-5 */
    @Column(name = "rating", nullable = false)
    private Byte rating;

    /** 评价标签列表（JSON 存储），白名单见 §10.1 */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tags", columnDefinition = "json")
    @TableField(value = "tags", typeHandler = JacksonTypeHandler.class)
    private List<String> tags;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField("created_at")
    private LocalDateTime createdAt;
}
