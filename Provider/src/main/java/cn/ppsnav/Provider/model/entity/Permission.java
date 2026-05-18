package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * 权限实体类
 * 对应数据库表：permission
 */
@Entity
@Table(name = "permission", indexes = {
        @Index(name = "idx_permission_code", columnList = "code")
})
@Data
public class Permission {

    /**
     * 权限ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 权限编码（唯一标识，如：user:view, order:create）
     */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    /**
     * 权限名称（中文描述，如：查看用户、创建订单）
     */
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    /**
     * 权限类型：1-菜单，2-按钮，3-接口
     */
    @Column(name = "type", nullable = false)
    private Integer type;

    /**
     * 父权限ID（用于构建权限树，0表示顶级权限）
     */
    @Column(name = "parent_id")
    private Long parentId = 0L;

    /**
     * 权限路径（前端路由路径或后端接口路径）
     */
    @Column(name = "path", length = 200)
    private String path;

    /**
     * 权限图标（前端菜单图标）
     */
    @Column(name = "icon", length = 50)
    private String icon;

    /**
     * 排序号（数字越小越靠前）
     */
    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    /**
     * 权限状态：0-禁用，1-启用
     */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /**
     * 权限描述
     */
    @Column(name = "description", length = 200)
    private String description;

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
     * 拥有此权限的用户列表（多对多关系的另一方）
     */
    @ManyToMany(mappedBy = "permissions", fetch = FetchType.LAZY)
    private Set<User> users = new HashSet<>();

    /**
     * 判断权限是否启用
     */
    public boolean isEnabled() {
        return this.status == 1;
    }
}
