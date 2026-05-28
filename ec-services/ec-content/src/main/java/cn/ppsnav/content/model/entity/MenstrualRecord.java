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
 * 经期记录主表。
 * 对应数据库表：menstrual_record
 * 用于存储用户经期阶段、身体状态、痛苦程度等每日经期记录。
 */
@Data
@Entity
@Table(name = "menstrual_record", indexes = {
        @Index(name = "idx_mr_user_id", columnList = "user_id"),
        @Index(name = "idx_mr_record_date", columnList = "record_date"),
        @Index(name = "idx_mr_user_date", columnList = "user_id,record_date"),
        @Index(name = "idx_mr_cycle_phase", columnList = "cycle_phase")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_mr_user_date", columnNames = {"user_id", "record_date"})
})
@TableName("menstrual_record")
public class MenstrualRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    /**
     * 经期阶段：1=经期 2=排卵期 3=安全期 4=预测经期 5=经前期 6=经后恢复期
     */
    @Column(name = "cycle_phase", nullable = false)
    private Integer cyclePhase;

    /**
     * 身体状态：1=良好 2=疲惫 3=腹胀 4=情绪波动 5=腰酸 6=痛经 7=乏力
     */
    @Column(name = "body_status", nullable = false)
    private Integer bodyStatus;

    /**
     * 疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重
     */
    @Column(name = "pain_level", nullable = false)
    private Integer painLevel;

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
