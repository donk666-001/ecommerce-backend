package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 节气主表。
 * 对应数据库表：solar_term
 * 用于存储二十四节气的基础信息、开始/结束时间及描述。
 */
@Data
@Entity
@Table(name = "solar_term", indexes = {
        @Index(name = "idx_term_no", columnList = "term_no"),
        @Index(name = "idx_term_start_time", columnList = "start_time"),
        @Index(name = "idx_term_end_time", columnList = "end_time")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_term_no", columnNames = {"term_no"})
})
@TableName("solar_term")
public class SolarTerm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "term_no", nullable = false)
    private Integer termNo;

    @Column(name = "term_name", nullable = false, length = 30)
    private String termName;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "short_desc", length = 255)
    private String shortDesc;

    @Lob
    @Column(name = "long_desc", columnDefinition = "TEXT")
    private String longDesc;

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
