package cn.ppsnav.user.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Data
@Accessors(chain = true)
@Entity
@Table(name = "user", indexes = {
        @Index(name = "idx_username", columnList = "username"),
        @Index(name = "idx_email", columnList = "email"),
        @Index(name = "idx_phone", columnList = "phone")
})
@TableName("user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "phone", unique = true, length = 20)
    private String phone;

    @Column(name = "nickname", length = 50)
    private String nickname;

    @Column(name = "avatar", length = 500)
    private String avatar;

    @Column(name = "gender")
    private Integer gender = 0;

    /**
     * 用户角色关联（多对多）
     * 由 JPA 负责管理中间表 user_role
     */
    @ManyToMany(fetch = FetchType.LAZY) // 推荐懒加载
    @JoinTable(
            name = "user_role", // 中间表表名
            joinColumns = @JoinColumn(name = "user_id"), // 当前实体 User 在中间表的外键
            inverseJoinColumns = @JoinColumn(name = "role_id") // 反向实体 Role 在中间表的外键
    )
    @TableField(exist = false) // 依然保留 MP 忽略，因为 MP 处理这种多对多关联很吃力，交给 JPA 维护
    private Set<Role> roles = new HashSet<>();

    @Column(name = "status", nullable = false)
    private Integer status = 1;  // 1=正常, 0=禁用, 2=锁定

    @Column(name = "last_login_time")
    private LocalDateTime lastLoginTime;

    /** 创建时间，INSERT 时由 MyBatis-Plus MetaObjectHandler 自动填充 */
    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间，INSERT 和 UPDATE 时由 MyBatis-Plus MetaObjectHandler 自动填充 */
    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
