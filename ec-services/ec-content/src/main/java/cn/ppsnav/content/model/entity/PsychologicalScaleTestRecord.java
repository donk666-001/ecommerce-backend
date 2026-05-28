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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 统一量表测试记录表。
 * 对应数据库表：psychological_scale_test_record
 * 用于存储用户每次测试的总分、标准分、结果等级、结果描述及结果 JSON。
 */
@Data
@Entity
@Table(name = "psychological_scale_test_record", indexes = {
        @Index(name = "idx_pstr_user_id", columnList = "user_id"),
        @Index(name = "idx_pstr_scale_code", columnList = "scale_code"),
        @Index(name = "idx_pstr_test_date", columnList = "test_date")
})
@TableName("psychological_scale_test_record")
public class PsychologicalScaleTestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "scale_code", nullable = false, length = 50)
    private String scaleCode;

    @Column(name = "test_date", nullable = false)
    private LocalDate testDate;

    @Column(name = "raw_score", nullable = false)
    private Double rawScore;

    @Column(name = "standard_score", nullable = false)
    private Double standardScore;

    @Column(name = "result_level", length = 50)
    private String resultLevel;

    @Lob
    @Column(name = "result_desc", columnDefinition = "TEXT")
    private String resultDesc;

    @Lob
    @Column(name = "result_json", columnDefinition = "TEXT")
    private String resultJson;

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
