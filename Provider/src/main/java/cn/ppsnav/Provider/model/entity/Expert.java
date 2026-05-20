package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "expert", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id")
})
@Data
public class Expert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 关联 user.id，唯一索引保证一个用户只有一条专家档案 */
    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "real_name", nullable = false, length = 50)
    private String realName;

    /** 专业领域 */
    @Column(name = "specialty", nullable = false, length = 100)
    private String specialty;

    /** 职称 */
    @Column(name = "title", length = 50)
    private String title;

    /** 所属机构 */
    @Column(name = "organization", length = 100)
    private String organization;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    /**
     * 在线状态：0-离线，1-在线
     * 主要靠 Redis TTL（key: consultation:expert:online:{id}），此字段作为持久化备用
     */
    @Column(name = "is_online", nullable = false)
    private Integer isOnline = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}