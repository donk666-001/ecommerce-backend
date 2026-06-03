package community.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 养生笔记资源表。
 * 对应数据库表：wellness_note_resource
 * 用于存储笔记对应的图片、视频、音频资源。
 */
@Data
@Entity
@Table(name = "wellness_note_resource", indexes = {
        @Index(name = "idx_wnr_note_id", columnList = "note_id"),
        @Index(name = "idx_wnr_resource_type", columnList = "resource_type")
})
@TableName("wellness_note_resource")
public class WellnessNoteResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "note_id", nullable = false)
    private Long noteId;

    /**
     * 资源类型：1=图片 2=视频 3=音频
     */
    @Column(name = "resource_type", nullable = false)
    private Integer resourceType;

    @Column(name = "url", nullable = false, length = 500)
    private String url;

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
