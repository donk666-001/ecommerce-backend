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

@Data
@Entity
@Table(name = "constitution_question", indexes = {
        @Index(name = "idx_cq_code", columnList = "question_code"),
        @Index(name = "idx_cq_status", columnList = "status"),
        @Index(name = "idx_cq_sort", columnList = "sort_order")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_cq_code", columnNames = {"question_code"})
})
@TableName("constitution_question")
public class ConstitutionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "question_code", nullable = false, length = 20)
    private String questionCode;

    @Column(name = "question_text", nullable = false, length = 500)
    private String questionText;

    @Column(name = "constitution_code", nullable = false, length = 30)
    private String constitutionCode;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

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
