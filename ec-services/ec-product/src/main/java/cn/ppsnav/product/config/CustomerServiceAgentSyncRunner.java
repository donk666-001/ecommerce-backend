package cn.ppsnav.product.config;

import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.service.CustomerServiceAgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ec-product 启动后自动补全缺失的客服资料。
 * 场景：ec-user 先于 ec-product 启动时，PredefinedUserConfig 的 Feign 调用失败被静默忽略，
 * 导致 customer_service_agent 表缺少对应记录。此 Runner 在 ec-product 就绪后补全。
 */
@Slf4j
@Component
@Order(100)
@RequiredArgsConstructor
public class CustomerServiceAgentSyncRunner implements CommandLineRunner {

    private final UserFeignClient userFeignClient;
    private final CustomerServiceAgentService agentService;

    @Override
    public void run(String... args) {
        try {
            Result<List<UserInfoDTO>> result = userFeignClient.getUsersByRoleCode(400);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                log.warn("[客服同步] 获取客服用户列表失败，跳过启动同步。result={}", result);
                return;
            }
            List<UserInfoDTO> agents = result.getData();
            for (UserInfoDTO user : agents) {
                agentService.upsertFromUserRole(
                        new CustomerServiceAgentUpsertDTO()
                                .setUserId(user.getId())
                                .setUsername(user.getUsername())
                                .setNickname(user.getNickname()));
            }
            log.info("[客服同步] 启动补全完成，共处理 {} 条记录", agents.size());
        } catch (Exception e) {
            log.warn("[客服同步] 启动补全异常，跳过（不影响服务启动）", e);
        }
    }
}
