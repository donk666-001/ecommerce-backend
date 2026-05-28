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
 * 情绪记录表。
 * 对应数据库表：emotion_record
 * 用于存储用户每日情绪评分（1~5）及备注，并支持近17日趋势查询。
 */
@Data
@Entity
@Table(name = "emotion_record", indexes = {
        @Index(name = "idx_emotion_user_id", columnList = "user_id"),
        @Index(name = "idx_emotion_record_date", columnList = "record_date"),
        @Index(name = "idx_emotion_user_date", columnList = "user_id,record_date")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_emotion_user_date", columnNames = {"user_id", "record_date"})
})
@TableName("emotion_record")
public class EmotionRecord {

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
     * 1=很差 2=低落 3=平静 4=愉悦 5=极佳
     */
    @Column(name = "emotion_score", nullable = false)
    private Integer emotionScore;

    @Lob
    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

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
