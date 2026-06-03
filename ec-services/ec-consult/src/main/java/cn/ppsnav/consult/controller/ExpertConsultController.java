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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "名医健康圈-在线咨询-专家视角", description = "专家接诊队列查询与回复接口")
@RestController
@RequestMapping("/consult/expert")
@RequiredArgsConstructor
public class ExpertConsultController {

    private final ConsultSessionService consultSessionService;
    private final ExpertFeignClient expertFeignClient;

    private ExpertBasicDTO resolveExpert(Long userId) {
        try {
            Result<ExpertBasicDTO> result = expertFeignClient.getExpertByUserId(userId);
            return result != null && result.isSuccess() ? result.getData() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private List<Long> resolveExpertIds(Long userId) {
        try {
            Result<List<Long>> result = expertFeignClient.getExpertIdsByUserId(userId);
            if (result != null && result.isSuccess()
                    && result.getData() != null && !result.getData().isEmpty()) {
                return result.getData();
            }
        } catch (Exception ignored) {
        }

        ExpertBasicDTO expert = resolveExpert(userId);
        return expert != null && expert.getId() != null ? List.of(expert.getId()) : List.of();
    }

    @GetMapping("/sessions")
    @Operation(summary = "专家接诊队列",
            description = "按 status 查询 HUMAN_PENDING 或 HUMAN_CHATTING 列表，按最后消息时间倒序")
    public Result<List<ExpertQueueItemVO>> listExpertSessions(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "HUMAN_PENDING | HUMAN_CHATTING")
            @RequestParam String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<Long> expertIds = resolveExpertIds(userId);
        if (expertIds.isEmpty()) return Result.failed(403, "非专家账号");
        return Result.success(
                consultSessionService.listExpertQueue(expertIds, status, page, pageSize)
        );
    }

    @PostMapping("/sessions/{id}/reply")
    @Operation(summary = "专家回复",
            description = "首次回复自动将状态 HUMAN_PENDING 转为 HUMAN_CHATTING，并推送专家接入事件")
    public Result<Map<String, Object>> reply(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody Map<String, String> body) {
        List<Long> expertIds = resolveExpertIds(userId);
        if (expertIds.isEmpty()) return Result.failed(403, "非专家账号");
        return Result.success(
                consultSessionService.expertReply(id, expertIds, body.get("content"))
        );
    }
}
