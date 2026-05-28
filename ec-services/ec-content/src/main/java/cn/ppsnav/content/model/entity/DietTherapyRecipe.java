package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 食疗方资源表。
 * 对应数据库表：diet_therapy_recipe
 * 用于存储节气或体质对应的食疗方信息。
 */
@Data
@Entity
@Table(name = "diet_therapy_recipe", indexes = {
        @Index(name = "idx_dtr_term_id", columnList = "solar_term_id"),
        @Index(name = "idx_dtr_property_level", columnList = "property_level"),
        @Index(name = "idx_dtr_food_name", columnList = "food_name")
})
@TableName("diet_therapy_recipe")
public class DietTherapyRecipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "solar_term_id", nullable = false)
    private Long solarTermId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solar_term_id", insertable = false, updatable = false)
    @TableField(exist = false)
    private SolarTerm solarTerm;

    @Column(name = "food_name", nullable = false, length = 100)
    private String foodName;

    @Column(name = "property_level", nullable = false)
    private Integer propertyLevel;

    @Lob
    @Column(name = "effect_text", nullable = false, columnDefinition = "TEXT")
    private String effectText;

    @Column(name = "usage_note", length = 500)
    private String usageNote;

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
