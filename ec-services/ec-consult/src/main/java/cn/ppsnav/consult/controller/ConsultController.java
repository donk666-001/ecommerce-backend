package cn.ppsnav.consult.controller;

import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.consult.model.dto.CreateSessionRequest;
import cn.ppsnav.consult.model.dto.ReviewRequest;
import cn.ppsnav.consult.model.entity.ConsultReview;
import cn.ppsnav.consult.model.entity.ConsultSession;
import cn.ppsnav.consult.model.enums.SessionStatus;
import cn.ppsnav.consult.model.vo.MessageVO;
import cn.ppsnav.consult.model.vo.SessionListItemVO;
import cn.ppsnav.consult.model.vo.SessionVO;
import cn.ppsnav.consult.service.ConsultMessageService;
import cn.ppsnav.consult.service.ConsultReviewService;
import cn.ppsnav.consult.service.ConsultSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 在线咨询 REST 接口（路径前缀 /consult，均需登录）
 */
@Tag(name = "名医健康圈-在线咨询", description = "会话创建、消息发送、转人工、评价接口")
@RestController
@RequestMapping("/consult")
@RequiredArgsConstructor
public class ConsultController {

    private final ConsultSessionService consultSessionService;
    private final ConsultMessageService consultMessageService;
    private final ConsultReviewService consultReviewService;
    private final ExpertFeignClient expertFeignClient;

    /** 创建或获取会话（同一用户+专家唯一） */
    @Operation(summary = "创建/获取咨询会话",
            description = "同一用户+专家唯一会话，重复调用返回已有会话 + 最近 50 条消息")
    @PostMapping("/sessions")
    public Result<SessionVO> createSession(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated CreateSessionRequest req) {
        return Result.success(consultSessionService.getOrCreateSession(userId, req.getExpertId()));
    }

    /** 查询会话列表 */
    @Operation(summary = "查询会话列表", description = "按最后消息时间倒序，可按 status 筛选")
    @GetMapping("/sessions")
    public Result<List<SessionListItemVO>> listSessions(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "状态筛选：AI_CHATTING / HUMAN_PENDING / HUMAN_CHATTING / CLOSED")
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(consultSessionService.listSessions(userId, status, page, pageSize));
    }

    /** 查询历史消息（游标分页），用户或对应专家均可查 */
    @Operation(summary = "查询历史消息",
            description = "before 为消息 ID，取更早消息；空则从最新开始。用户或会话对应专家均可访问")
    @GetMapping("/sessions/{id}/messages")
    public Result<List<MessageVO>> getMessages(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "游标：只取 ID < before 的消息") @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "50") int pageSize) {
        ConsultSession session = consultSessionService.getById(id);
        if (session == null) return Result.failed(404, "会话不存在");
        boolean isOwner = session.getUserId().equals(userId);
        if (!isOwner) {
            try {
                ExpertBasicDTO expert = expertFeignClient.getExpertByUserId(userId).getData();
                isOwner = expert != null && session.getExpertId().equals(expert.getId());
            } catch (Exception ignored) {}
        }
        if (!isOwner) return Result.failed(403, "无权查看该会话消息");
        return Result.success(
                consultMessageService.getHistory(id, before, pageSize).stream()
                        .map(m -> {
                            MessageVO vo = new MessageVO();
                            vo.setId(m.getId());
                            vo.setSenderType(m.getSenderType());
                            vo.setContentType(m.getContentType());
                            vo.setContent(m.getContent());
                            vo.setCreatedAt(m.getCreatedAt());
                            return vo;
                        }).collect(Collectors.toList())
        );
    }

    /** HTTP 降级发消息（WebSocket 不可用时） */
    @Operation(summary = "发送消息（HTTP 降级）", description = "优先使用 WebSocket，此接口为降级兜底")
    @PostMapping("/sessions/{id}/messages")
    public Result<Map<String, Object>> sendMessage(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody Map<String, String> body) {
        return Result.success(consultSessionService.processMessage(id, userId, body.get("content")));
    }

    /** 转人工 */
    @Operation(summary = "转人工", description = "AI 生成预问诊小结，通知专家，状态变 HUMAN_PENDING")
    @PostMapping("/sessions/{id}/transfer")
    public Result<Map<String, Object>> transfer(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return Result.success(consultSessionService.transferToHuman(id, userId));
    }

    /** 关闭会话 */
    @Operation(summary = "关闭会话", description = "状态变 CLOSED，STOMP 推送关闭事件")
    @PostMapping("/sessions/{id}/close")
    public Result<Void> close(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        consultSessionService.closeSession(id, userId);
        return Result.success();
    }

    /** 提交评价（会话关闭后可提交一次） */
    @Operation(summary = "提交评价", description = "会话关闭后可提交一次，UK 约束防重复")
    @PostMapping("/sessions/{id}/review")
    public Result<Void> review(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated ReviewRequest req) {
        ConsultSession session = consultSessionService.getById(id);
        if (session == null || !session.getUserId().equals(userId)) {
            return Result.failed(403, "无权操作");
        }
        if (session.getStatus() != SessionStatus.CLOSED) {
            return Result.failed(400, "会话尚未关闭");
        }
        ConsultReview review = new ConsultReview();
        review.setSessionId(id);
        review.setUserId(userId);
        review.setExpertId(session.getExpertId());
        review.setRating(req.getRating().byteValue());
        review.setTags(req.getTags());
        review.setComment(req.getComment());
        try {
            consultReviewService.save(review);
        } catch (Exception e) {
            return Result.failed(400, "已提交过评价");
        }
        return Result.success();
    }
}
