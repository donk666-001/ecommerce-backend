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
 * 养生动态表。
 * 对应数据库表：wellness_dynamic
 * 用于存储用户发布的养生动态、短内容或图文动态。
 */
@Data
@Entity
@Table(name = "wellness_dynamic", indexes = {
        @Index(name = "idx_wd_user_id", columnList = "user_id"),
        @Index(name = "idx_wd_dynamic_type", columnList = "dynamic_type")
})
@TableName("wellness_dynamic")
public class WellnessDynamic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 动态内容
     */
    @Column(name = "content", nullable = false, length = 5000)
    private String content;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    /**
     * 动态类型：1=图文 2=视频 3=纯文字 4=音频
     */
    @Column(name = "dynamic_type", nullable = false)
    private Integer dynamicType;

    /**
     * 状态：1=正常 0=隐藏/删除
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
