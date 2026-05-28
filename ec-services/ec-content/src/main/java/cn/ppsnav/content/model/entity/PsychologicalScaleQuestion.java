package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 统一量表题目表。
 * 对应数据库表：psychological_scale_question
 * 用于存储各量表下的题目、题号、排序以及是否反向计分。
 */
@Data
@Entity
@Table(name = "psychological_scale_question", indexes = {
        @Index(name = "idx_psq_scale_id", columnList = "scale_id"),
        @Index(name = "idx_psq_question_no", columnList = "question_no"),
        @Index(name = "idx_psq_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_psq_scale_question_no", columnNames = {"scale_id", "question_no"})
})
@TableName("psychological_scale_question")
public class PsychologicalScaleQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "scale_id", nullable = false)
    private Long scaleId;

    @Column(name = "question_no", nullable = false, length = 20)
    private String questionNo;

    @Column(name = "question_text", nullable = false, length = 500)
    private String questionText;

    @Column(name = "reverse_score", nullable = false)
    private Integer reverseScore = 0;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 1;

    @Column(name = "status", nullable = false)
    private Integer status = 1;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
