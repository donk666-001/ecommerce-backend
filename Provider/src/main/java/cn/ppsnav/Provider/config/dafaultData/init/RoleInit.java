package cn.ppsnav.Provider.config.dafaultData.init;

import cn.ppsnav.Provider.config.dafaultData.DefaultRoles;
import cn.ppsnav.Provider.model.entity.Role;
import cn.ppsnav.Provider.repository.User.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoleInit implements CommandLineRunner {

    @Value("${default-data.init-enabled.role:true}")
    private boolean needRun;

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        if (Objects.equals(needRun, false)) {
            log.info("默认角色初始化已禁用，跳过...");
            return;
        }
        // 检查是否启用角色初始化
        log.info("开始初始化默认角色...");

        List<DefaultRoles> defaultRoles = Arrays.asList(DefaultRoles.values());
        int createdCount = 0;
        int skippedCount = 0;

        for (DefaultRoles defaultRole : defaultRoles) {
            if (roleRepository.existsByCode(defaultRole.getCode())) {
                skippedCount++;
                log.debug("角色已存在，跳过: {}", defaultRole.getCode());
                continue;
            }

            Role role = new Role();
            role.setCode(defaultRole.getCode());
            role.setName(defaultRole.getName());
            role.setType(defaultRole.getType());
            role.setDescription(defaultRole.getDescription());
            role.setSortOrder(defaultRole.getSortOrder());
            role.setStatus(1);

            roleRepository.save(role);
            createdCount++;
            log.debug("创建角色: {}", defaultRole.getCode());
        }

        log.info("角色初始化完成！新建: {}, 跳过: {}, 总计: {}",
                createdCount, skippedCount, defaultRoles.size());
    }
}
