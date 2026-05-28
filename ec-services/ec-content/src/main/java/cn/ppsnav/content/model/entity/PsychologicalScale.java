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
 * 统一量表定义表。
 * 对应数据库表：psychological_scale
 * 用于存储 SAS、SDS、PSS、CONSTITUTION 等量表的基础信息。
 */
@Data
@Entity
@Table(name = "psychological_scale", indexes = {
        @Index(name = "idx_ps_scale_code", columnList = "scale_code"),
        @Index(name = "idx_ps_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_ps_scale_code", columnNames = {"scale_code"})
})
@TableName("psychological_scale")
public class PsychologicalScale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "scale_code", nullable = false, length = 50)
    private String scaleCode;

    @Column(name = "scale_name", nullable = false, length = 100)
    private String scaleName;

    @Lob
    @Column(name = "scale_desc", columnDefinition = "TEXT")
    private String scaleDesc;

    @Column(name = "question_count", nullable = false)
    private Integer questionCount;

    @Column(name = "total_score_min", nullable = false)
    private Integer totalScoreMin;

    @Column(name = "total_score_max", nullable = false)
    private Integer totalScoreMax;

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
