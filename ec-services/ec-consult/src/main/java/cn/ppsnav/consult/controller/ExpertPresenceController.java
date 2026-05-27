package cn.ppsnav.consult.controller;

import cn.ppsnav.consult.service.ExpertPresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * 咨询服务内部接口（仅供 ec-expert 通过 Feign 调用，网关不对外暴露）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/consult")
public class ExpertPresenceController {

    private final ExpertPresenceService expertPresenceService;

    /**
     * 返回当前 STOMP 连接活跃的专家 ID 集合。
     * 消费方：ec-expert.ExpertServiceImpl.getRecommendExperts()
     */
    @GetMapping("/online-experts")
    public Set<Long> getOnlineExpertIds() {
        return expertPresenceService.getOnlineExpertIds();
    }
}
