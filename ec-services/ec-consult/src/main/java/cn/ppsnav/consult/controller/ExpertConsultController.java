package cn.ppsnav.consult.controller;

import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.consult.model.vo.ExpertQueueItemVO;
import cn.ppsnav.consult.service.ConsultSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 在线咨询 — 专家视角接口（路径前缀 /consult/expert，均需登录且请求者须有专家记录）
 */
@Tag(name = "名医健康圈-在线咨询-专家视角", description = "专家接诊队列查询与回复接口")
@RestController
@RequestMapping("/consult/expert")
@RequiredArgsConstructor
public class ExpertConsultController {

    private final ConsultSessionService consultSessionService;
    private final ExpertFeignClient expertFeignClient;

    /** 从 X-User-Id 解析专家身份，非专家账号返回 null */
    private ExpertBasicDTO resolveExpert(Long userId) {
        try {
            return expertFeignClient.getExpertByUserId(userId).getData();
        } catch (Exception e) {
            return null;
        }
    }

    /** 查询专家接诊队列（HUMAN_PENDING 待接诊 / HUMAN_CHATTING 咨询中） */
    @GetMapping("/sessions")
    @Operation(summary = "专家接诊队列",
            description = "按 status 查询 HUMAN_PENDING 或 HUMAN_CHATTING 列表，按最后消息时间倒序")
    public Result<List<ExpertQueueItemVO>> listExpertSessions(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "HUMAN_PENDING | HUMAN_CHATTING")
            @RequestParam String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        ExpertBasicDTO expert = resolveExpert(userId);
        if (expert == null) return Result.failed(403, "非专家账号");
        return Result.success(
                consultSessionService.listExpertQueue(expert.getId(), status, page, pageSize)
        );
    }

    /** 专家发消息，首次发消息自动将 HUMAN_PENDING → HUMAN_CHATTING */
    @PostMapping("/sessions/{id}/reply")
    @Operation(summary = "专家回复",
            description = "首次回复自动将状态 HUMAN_PENDING → HUMAN_CHATTING，推送 STOMP consult.expert_joined 帧")
    public Result<Map<String, Object>> reply(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody Map<String, String> body) {
        ExpertBasicDTO expert = resolveExpert(userId);
        if (expert == null) return Result.failed(403, "非专家账号");
        return Result.success(
                consultSessionService.expertReply(id, expert.getId(), body.get("content"))
        );
    }
}
