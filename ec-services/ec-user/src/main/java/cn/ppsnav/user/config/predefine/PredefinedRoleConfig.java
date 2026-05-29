package cn.ppsnav.user.config.predefine;

import cn.ppsnav.user.model.entity.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 预定义角色配置类
 * 在应用启动时自动创建预定义的角色数据
 */
@Component
@Order(1) // 确保角色先创建
public class PredefinedRoleConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) throws Exception {
        // 检查是否已存在预定义角色
        Long roleCount = entityManager.createQuery("SELECT COUNT(r) FROM Role r WHERE r.code IN (100, 200, 300,400)", Long.class)
                .getSingleResult();

        if (roleCount < 3) {
            // 创建预定义角色
            List<Role> predefinedRoles = Arrays.asList(
                    createRole(100L, "系统管理员角色"),
                    createRole(200L, "系统专家角色"),
                    createRole(300L, "系统普通用户角色"),
                    createRole(400L, "客服")
            );

            // 保存预定义角色
            for (Role role : predefinedRoles) {
                entityManager.persist(role);
            }

            entityManager.flush();
        }
    }

    private Role createRole(Long code, String description) {
        return new Role().setCode(code).setDescription(description);
    }
}
