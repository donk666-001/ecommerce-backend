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
 * 养生动态评论表。
 * 对应数据库表：wellness_dynamic_comment
 * 用于存储用户对养生动态的评论内容。
 */
@Data
@Entity
@Table(name = "wellness_dynamic_comment", indexes = {
        @Index(name = "idx_wdc_dynamic_id", columnList = "dynamic_id"),
        @Index(name = "idx_wdc_user_id", columnList = "user_id"),
        @Index(name = "idx_wdc_parent_id", columnList = "parent_id")
})
@TableName("wellness_dynamic_comment")
public class WellnessDynamicComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "dynamic_id", nullable = false)
    private Long dynamicId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 父评论ID，一级评论则为 null
     */
    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    /**
     * 状态：1=正常，0=隐藏/删除
     */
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
