package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 节气养生内容表。
 * 对应数据库表：solar_term_health_content
 * 用于存储某个节气对应的养生建议、内容标题和展示顺序。
 */
@Data
@Entity
@Table(name = "solar_term_health_content", indexes = {
        @Index(name = "idx_sthc_term_id", columnList = "solar_term_id"),
        @Index(name = "idx_sthc_type", columnList = "content_type"),
        @Index(name = "idx_sthc_sort", columnList = "sort_order")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_sthc_term_type_sort", columnNames = {"solar_term_id", "content_type", "sort_order"})
})
@TableName("solar_term_health_content")
public class SolarTermHealthContent {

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

    /**
     * 内容类型：1=养生建议 2=食疗推荐 3=作息建议 4=情绪调理
     */
    @Column(name = "content_type", nullable = false)
    private Integer contentType;

    @Column(name = "content_title", nullable = false, length = 100)
    private String contentTitle;

    @Column(name = "content_icon", length = 20)
    private String contentIcon;

    @Lob
    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 1;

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
