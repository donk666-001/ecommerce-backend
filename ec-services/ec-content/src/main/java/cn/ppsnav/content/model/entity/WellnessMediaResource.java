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
 * 养生智库媒体资源表。
 * 对应数据库表：wellness_media_resource
 * 用于存储助眠音律、冥想引导音频等媒体资源信息。
 */
@Data
@Entity
@Table(name = "wellness_media_resource", indexes = {
        @Index(name = "idx_wmr_media_code", columnList = "media_code"),
        @Index(name = "idx_wmr_media_type", columnList = "media_type"),
        @Index(name = "idx_wmr_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_wmr_media_code", columnNames = {"media_code"})
})
@TableName("wellness_media_resource")
public class WellnessMediaResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "media_code", nullable = false, length = 50)
    private String mediaCode;

    @Column(name = "media_name", nullable = false, length = 100)
    private String mediaName;

    /**
     * sleep_music / meditation_audio
     */
    @Column(name = "media_type", nullable = false, length = 30)
    private String mediaType;

    @Column(name = "media_category", nullable = false, length = 30)
    private String mediaCategory;

    @Column(name = "media_url", nullable = false, length = 500)
    private String mediaUrl;

    @Lob
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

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
