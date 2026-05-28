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
 * 统一量表选项表。
 * 对应数据库表：psychological_scale_option
 * 用于存储题目选项、选项文字、分值及排序。
 */
@Data
@Entity
@Table(name = "psychological_scale_option", indexes = {
        @Index(name = "idx_pso_question_id", columnList = "question_id"),
        @Index(name = "idx_pso_option_code", columnList = "option_code")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_pso_question_option", columnNames = {"question_id", "option_code"})
})
@TableName("psychological_scale_option")
public class PsychologicalScaleOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "option_code", nullable = false, length = 10)
    private String optionCode;

    @Column(name = "option_text", nullable = false, length = 50)
    private String optionText;

    @Column(name = "score_value", nullable = false)
    private Integer scoreValue;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 1;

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
