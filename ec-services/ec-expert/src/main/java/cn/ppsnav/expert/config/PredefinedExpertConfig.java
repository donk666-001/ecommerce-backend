package cn.ppsnav.expert.config;

import cn.ppsnav.expert.service.ExpertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(20)
@RequiredArgsConstructor
public class PredefinedExpertConfig implements CommandLineRunner {

    private final ExpertService expertService;

    @Override
    public void run(String... args) {
        try {
            expertService.ensurePredefinedExpertAccount();
        } catch (Exception e) {
            log.warn("[PredefinedExpert] 初始化预设专家资料失败，将在接口访问时再次补齐: {}", e.getMessage());
        }
    }
}
