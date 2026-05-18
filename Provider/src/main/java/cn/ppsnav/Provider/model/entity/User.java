package cn.ppsnav.Provider.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * 用户实体类
 * 对应数据库表：user
 */
@Entity
@Table(name = "user", indexes = {
        @Index(name = "idx_username", columnList = "username"),
        @Index(name = "idx_email", columnList = "email"),
        @Index(name = "idx_phone", columnList = "phone")
})
@Data
public class User {

    /**
     * 用户ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 用户名（唯一，用于登录）
     */
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /**
     * 密码（BCrypt加密存储）
     * 注意：此字段不应暴露给前端
     */
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    /**
     * 邮箱（唯一）
     */
    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    /**
     * 手机号
     */
    @Column(name = "phone", unique = true, length = 20)
    private String phone;

    /**
     * 昵称
     */
    @Column(name = "nickname", length = 50)
    private String nickname;

    /**
     * 头像URL
     */
    @Column(name = "avatar", length = 500)
    private String avatar;

    /**
     * 性别：0-未知，1-男，2-女
     */
    @Column(name = "gender")
    private Integer gender = 0;

    /**
     * 用户状态：0-禁用，1-正常，2-锁定
     */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /**
     * 最后登录时间
     */
    @Column(name = "last_login_time")
    private LocalDateTime lastLoginTime;

    /**
     * 最后登录IP
     */
    @Column(name = "last_login_ip", length = 50)
    private String lastLoginIp;

    /**
     * 创建时间（自动填充）
     */
    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间（自动更新）
     */
    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除时间（null表示未删除）
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * 用户拥有的角色列表（多对多关系）
     * fetch = FetchType.LAZY 懒加载，避免性能问题
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_role",
            joinColumns = @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_role_user")),
            inverseJoinColumns = @JoinColumn(name = "role_id", foreignKey = @ForeignKey(name = "fk_user_role_role"))
    )
    @TableField(exist = false)
    private Set<Role> roles = new HashSet<>();

    /**
     * 用户拥有的权限列表（多对多关系）
     * 注意：权限可以通过角色间接获得，也可以直接分配给用户
     * fetch = FetchType.LAZY 懒加载，避免性能问题
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_permission",
            joinColumns = @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_permission_user")),
            inverseJoinColumns = @JoinColumn(name = "permission_id", foreignKey = @ForeignKey(name = "fk_user_permission_permission"))
    )
    @TableField(exist = false)
    private Set<Permission> permissions = new HashSet<>();

    /**
     * 判断账户是否可用
     */
    public boolean isEnabled() {
        return this.status == 1 && this.deletedAt == null;
    }

    /**
     * 判断账户是否被锁定
     */
    public boolean isLocked() {
        return this.status == 2;
    }
}
