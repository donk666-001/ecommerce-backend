package cn.ppsnav.user.config.predefine;

import cn.ppsnav.api.product.client.ProductFeignClient;
import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.user.model.entity.Role;
import cn.ppsnav.user.model.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 预定义用户配置类
 * 在应用启动时自动创建预定义的用户数据
 */
@Slf4j
@Component
@Order(2) // 确保在角色创建之后执行
public class PredefinedUserConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    private final PasswordEncoder passwordEncoder;
    private final ProductFeignClient productFeignClient;

    public PredefinedUserConfig(PasswordEncoder passwordEncoder, ProductFeignClient productFeignClient) {
        this.passwordEncoder = passwordEncoder;
        this.productFeignClient = productFeignClient;
    }

    @Override
    @Transactional
    public void run(String @NotNull ... args) throws Exception {
        // 检查是否已存在预定义用户
        Long userCount = entityManager.createQuery("SELECT COUNT(u) FROM User u WHERE u.username IN ('admin', 'expert', 'user')", Long.class).getSingleResult();

        if (userCount < 3) {
            // 获取预定义角色
            Role adminRole = entityManager.createQuery("SELECT r FROM Role r WHERE r.code = 100", Role.class).getSingleResult();
            Role expertRole = entityManager.createQuery("SELECT r FROM Role r WHERE r.code = 200", Role.class).getSingleResult();
            Role userRole = entityManager.createQuery("SELECT r FROM Role r WHERE r.code = 300", Role.class).getSingleResult();
            Role customerRole = entityManager.createQuery("SELECT r FROM Role r WHERE r.code = 400", Role.class).getSingleResult();

            // 创建预定义用户
            List<User> predefinedUsers = Arrays.asList(createUser("admin", "admin@163.com", "管理员"), createUser("expert", "expert@163.com", "专家"), createUser("user", "user@163.com", "普通用户"), createUser("CS001", "customer@163.com", "客服"));

            // 保存预定义用户
            for (User user : predefinedUsers) {
                entityManager.persist(user);
            }

            // 创建用户的关联角色
            for (User user : predefinedUsers) {
                String username = user.getUsername();
                if ("admin".equals(username)) {
                    user.getRoles().add(adminRole);
                } else if ("expert".equals(username)) {
                    user.getRoles().add(expertRole);
                } else if ("user".equals(username)) {
                    user.getRoles().add(userRole);
                } else if ("CS001".equals(username)) {
                    user.getRoles().add(customerRole);
                }
            }

            entityManager.flush();
        }
        ensureCustomerServiceUser();
    }

    private void ensureCustomerServiceUser() {
        Role customerRole = entityManager
                .createQuery("SELECT r FROM Role r WHERE r.code = 400", Role.class)
                .getSingleResult();
        List<User> users = entityManager
                .createQuery("SELECT u FROM User u WHERE u.username = :username", User.class)
                .setParameter("username", "CS001")
                .getResultList();
        User user = users.isEmpty()
                ? createUser("CS001", "customer@163.com", "客服")
                : users.get(0);

        if (users.isEmpty()) {
            entityManager.persist(user);
        }
        if (!user.getRoles().contains(customerRole)) {
            user.getRoles().add(customerRole);
        }
        entityManager.flush();
        syncCustomerServiceAgent(user);
    }

    private void syncCustomerServiceAgent(User user) {
        try {
            Result<Void> result = productFeignClient.upsertCustomerServiceAgent(
                    new CustomerServiceAgentUpsertDTO()
                            .setUserId(user.getId())
                            .setUsername(user.getUsername())
                            .setNickname(user.getNickname()));
            if (result == null || !result.isSuccess()) {
                log.warn(
                        "预置客服资料同步失败 userId={}, username={}, message={}",
                        user.getId(),
                        user.getUsername(),
                        result == null ? "商品服务无响应" : result.getMessage()
                );
            }
        } catch (Exception ex) {
            log.warn("预置客服资料同步异常 userId={}, username={}", user.getId(), user.getUsername(), ex);
        }
    }

    private User createUser(String username, String email, String nickName) {
        return new User().setUsername(username).setPassword(passwordEncoder.encode("123456")).setEmail(email).setNickname(nickName);
    }
}
