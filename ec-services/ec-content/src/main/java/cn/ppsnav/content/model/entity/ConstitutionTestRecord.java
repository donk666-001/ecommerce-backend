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

@Data
@Entity
@Table(name = "constitution_test_record", indexes = {
        @Index(name = "idx_ctr_user_id", columnList = "user_id"),
        @Index(name = "idx_ctr_test_date", columnList = "test_date")
})
@TableName("constitution_test_record")
public class ConstitutionTestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "test_date", nullable = false)
    private LocalDate testDate;

    @Column(name = "primary_constitution_code", nullable = false, length = 30)
    private String primaryConstitutionCode;

    @Column(name = "primary_constitution_name", nullable = false, length = 30)
    private String primaryConstitutionName;

    @Column(name = "primary_score", nullable = false)
    private Double primaryScore;

    @Column(name = "secondary_constitution_code", length = 30)
    private String secondaryConstitutionCode;

    @Column(name = "secondary_constitution_name", length = 30)
    private String secondaryConstitutionName;

    @Column(name = "secondary_score")
    private Double secondaryScore;

    @Lob
    @Column(name = "dimension_scores_json", columnDefinition = "TEXT", nullable = false)
    private String dimensionScoresJson;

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
