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
 * 冥想引导内容表。
 * 对应数据库表：meditation_content
 * 用于存储面向情绪、压力、睡眠改善的冥想引导内容。
 */
@Data
@Entity
@Table(name = "meditation_content", indexes = {
        @Index(name = "idx_mc_content_code", columnList = "content_code"),
        @Index(name = "idx_mc_content_type", columnList = "content_type"),
        @Index(name = "idx_mc_content_category", columnList = "content_category"),
        @Index(name = "idx_mc_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_mc_content_code", columnNames = {"content_code"})
})
@TableName("meditation_content")
public class MeditationContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 内容编码 */
    @Column(name = "content_code", nullable = false, length = 50)
    private String contentCode;

    /** 内容标题 */
    @Column(name = "content_title", nullable = false, length = 100)
    private String contentTitle;

    /** 内容副标题 */
    @Column(name = "content_subtitle", length = 200)
    private String contentSubtitle;

    /** 内容类型：audio/video/text/mixed */
    @Column(name = "content_type", nullable = false, length = 20)
    private String contentType;

    /** 内容分类：sleep_relief/stress_relief/breathing/mindfulness/constitution */
    @Column(name = "content_category", nullable = false, length = 30)
    private String contentCategory;

    /** 封面图 */
    @Column(name = "content_cover", length = 500)
    private String contentCover;

    /** 音频地址 */
    @Column(name = "audio_url", length = 500)
    private String audioUrl;

    /** 视频地址 */
    @Column(name = "video_url", length = 500)
    private String videoUrl;

    /** 引导文案 */
    @Lob
    @Column(name = "script_text", columnDefinition = "TEXT")
    private String scriptText;

    /** 时长（分钟） */
    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    /** 标签 JSON */
    @Lob
    @Column(name = "tag_json", columnDefinition = "TEXT")
    private String tagJson;

    /** 适用体质 */
    @Column(name = "target_constitution", length = 50)
    private String targetConstitution;

    /** 适用经期阶段 */
    @Column(name = "target_cycle_phase")
    private Integer targetCyclePhase;

    /** 适合睡眠类型 */
    @Column(name = "target_sleep_type", length = 50)
    private String targetSleepType;

    /** 状态：1启用 0禁用 */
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
