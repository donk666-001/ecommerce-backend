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
 * 经期养生方案表。
 * 对应数据库表：menstrual_health_plan
 * 用于存储月经期、卵泡期、排卵期、黄体期四个阶段对应的养生建议、方案内容和排序。
 */
@Data
@Entity
@Table(name = "menstrual_health_plan", indexes = {
        @Index(name = "idx_mhp_cycle_phase", columnList = "cycle_phase"),
        @Index(name = "idx_mhp_status", columnList = "status")
})
@TableName("menstrual_health_plan")
public class MenstrualHealthPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期
     */
    @Column(name = "cycle_phase", nullable = false)
    private Integer cyclePhase;

    @Column(name = "plan_name", nullable = false, length = 100)
    private String planName;

    @Lob
    @Column(name = "plan_content", nullable = false, columnDefinition = "TEXT")
    private String planContent;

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
