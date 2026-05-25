package cn.ppsnav.expert.model.entity;

import cn.ppsnav.expert.model.enums.ExpertStatus;
import cn.ppsnav.expert.model.enums.RoleType;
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
 * 专家主表实体
 */
@Data
@Entity
@Table(name = "expert")
@TableName("expert")
public class Expert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 关联 user.id，每个用户最多一条专家记录 */
    @Column(name = "user_id", nullable = false, unique = true)
    @TableField("user_id")
    private Long userId;

    /** 专家类型 */
    @Enumerated(EnumType.STRING)
    @Column(name = "role_type", nullable = false, length = 20)
    @TableField("role_type")
    private RoleType roleType;

    @Column(name = "real_name", nullable = false, length = 64)
    @TableField("real_name")
    private String realName;

    /** 所在医院/机构 */
    @Column(name = "hospital", length = 128)
    private String hospital;

    /** 擅长方向 */
    @Column(name = "good_at", length = 255)
    @TableField("good_at")
    private String goodAt;

    /** 个人简介（认证时填写，卡片和详情页共用） */
    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    @Column(name = "avatar", length = 255)
    private String avatar;

    /** 专家状态 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExpertStatus status = ExpertStatus.PENDING;

    /** 审核通过时间（即入驻时间） */
    @Column(name = "approved_at")
    @TableField("approved_at")
    private LocalDateTime approvedAt;

    /** 最后活跃时间（用于判断在线状态） */
    @Column(name = "last_active_at")
    @TableField("last_active_at")
    private LocalDateTime lastActiveAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField("created_at")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
