package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * 角色实体类
 * 对应数据库表：role
 */
@Entity
@Table(name = "role", indexes = {
        @Index(name = "idx_role_code", columnList = "code")
})
@Data
public class Role {

    /**
     * 角色ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 角色编码（唯一标识，如：admin, user, manager）
     */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    /**
     * 角色名称（中文描述，如：管理员、普通用户、经理）
     */
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    /**
     * 角色类型：1-系统角色，2-自定义角色
     */
    @Column(name = "type", nullable = false)
    private Integer type = 2;

    /**
     * 父角色ID（用于构建角色树，0表示顶级角色）
     */
    @Column(name = "parent_id")
    private Long parentId = 0L;

    /**
     * 角色描述
     */
    @Column(name = "description", length = 200)
    private String description;

    /**
     * 排序号（数字越小越靠前）
     */
    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    /**
     * 角色状态：0-禁用，1-启用
     */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /**
     * 创建时间（自动填充）
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间（自动更新）
     */
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 角色拥有的权限列表（多对多关系）
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "role_permission",
            joinColumns = @JoinColumn(name = "role_id", foreignKey = @ForeignKey(name = "fk_role_permission_role")),
            inverseJoinColumns = @JoinColumn(name = "permission_id", foreignKey = @ForeignKey(name = "fk_role_permission_permission"))
    )
    private Set<Permission> permissions = new HashSet<>();

    /**
     * 判断角色是否启用
     */
    public boolean isEnabled() {
        return this.status == 1;
    }
}
