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
@Table(name = "constitution_test_answer", indexes = {
        @Index(name = "idx_cta_record_id", columnList = "test_record_id"),
        @Index(name = "idx_cta_question_code", columnList = "question_code")
})
@TableName("constitution_test_answer")
public class ConstitutionTestAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "test_record_id", nullable = false)
    private Long testRecordId;

    @Column(name = "question_code", nullable = false, length = 20)
    private String questionCode;

    @Column(name = "question_text", nullable = false, length = 500)
    private String questionText;

    @Column(name = "option_code", nullable = false, length = 10)
    private String optionCode;

    @Column(name = "option_text", nullable = false, length = 50)
    private String optionText;

    @Column(name = "score_value", nullable = false)
    private Integer scoreValue;

    @Column(name = "constitution_code", nullable = false, length = 30)
    private String constitutionCode;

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
