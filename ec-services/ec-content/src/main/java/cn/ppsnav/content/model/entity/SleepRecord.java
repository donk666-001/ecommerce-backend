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
 * 睡眠记录表。
 * 对应数据库表：sleep_record
 * 用于存储用户单次睡眠段记录，支持多次睡眠、苹果手表分段导入和周统计。
 */
@Data
@Entity
@Table(name = "sleep_record", indexes = {
        @Index(name = "idx_sleep_user_id", columnList = "user_id"),
        @Index(name = "idx_sleep_record_date", columnList = "record_date"),
        @Index(name = "idx_sleep_user_date", columnList = "user_id,record_date"),
        @Index(name = "idx_sleep_stage", columnList = "sleep_stage")
})
@TableName("sleep_record")
public class SleepRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @Column(name = "sleep_time", nullable = false)
    private LocalDateTime sleepTime;

    @Column(name = "wake_time", nullable = false)
    private LocalDateTime wakeTime;

    @Column(name = "sleep_minutes", nullable = false)
    private Integer sleepMinutes;

    /**
     * 睡眠质量：1=很差 2=较差 3=一般 4=较好 5=很好
     */
    @Column(name = "sleep_quality", nullable = false)
    private Integer sleepQuality;

    /**
     * awake / core / deep / rem
     */
    @Column(name = "sleep_stage", nullable = false, length = 20)
    private String sleepStage = "core";

    @Lob
    @Column(name = "sleep_tags_json", columnDefinition = "TEXT")
    private String sleepTagsJson;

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
