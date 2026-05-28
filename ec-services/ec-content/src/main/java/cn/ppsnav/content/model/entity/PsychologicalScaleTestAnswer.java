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
 * 统一量表测试答案明细表。
 * 对应数据库表：psychological_scale_test_answer
 * 用于存储用户每次测试中每道题的答案、选项、得分及是否反向计分。
 */
@Data
@Entity
@Table(name = "psychological_scale_test_answer", indexes = {
        @Index(name = "idx_psta_record_id", columnList = "test_record_id"),
        @Index(name = "idx_psta_question_id", columnList = "question_id")
})
@TableName("psychological_scale_test_answer")
public class PsychologicalScaleTestAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "test_record_id", nullable = false)
    private Long testRecordId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "question_no", nullable = false, length = 20)
    private String questionNo;

    @Column(name = "question_text", nullable = false, length = 500)
    private String questionText;

    @Column(name = "option_code", nullable = false, length = 10)
    private String optionCode;

    @Column(name = "option_text", nullable = false, length = 50)
    private String optionText;

    @Column(name = "score_value", nullable = false)
    private Integer scoreValue;

    @Column(name = "reverse_scored", nullable = false)
    private Integer reverseScored = 0;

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
