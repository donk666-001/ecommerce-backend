package cn.ppsnav.ai.controller;

import cn.ppsnav.ai.model.dto.butler.CreateSessionRequest;
import cn.ppsnav.ai.model.vo.butler.AiButlerMessageVO;
import cn.ppsnav.ai.model.vo.butler.AiButlerSessionVO;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.common.core.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai-butler")
@RequiredArgsConstructor
@Tag(name = "AI 管家会话", description = "会话创建、历史查询、消息列表、删除会话、取消生成")
public class AiButlerController {

    private final AiButlerService aiButlerService;

    @PostMapping("/sessions")
    @Operation(summary = "创建新会话", description = "为当前用户创建一个 ACTIVE 状态的 AI 管家会话")
    public Result<AiButlerSessionVO> createSession(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody(required = false) CreateSessionRequest request) {
        String title = request != null ? request.getTitle() : null;
        return Result.success(aiButlerService.createSession(userId, title));
    }

    @GetMapping("/sessions")
    @Operation(summary = "查询历史会话列表", description = "按最近消息时间倒序返回当前用户的所有 ACTIVE 会话")
    public Result<List<AiButlerSessionVO>> listSessions(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") @Parameter(description = "页码") int page,
            @RequestParam(defaultValue = "20") @Parameter(description = "每页条数") int pageSize) {
        return Result.success(aiButlerService.listSessions(userId, page, pageSize));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "删除历史会话", description = "仅允许当前用户删除自己的 AI 管家会话")
    public Result<Void> deleteSession(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable @Parameter(description = "会话 ID") Long sessionId) {
        aiButlerService.deleteSession(sessionId, userId);
        return Result.success();
    }

    @GetMapping("/sessions/{sessionId}/messages")
    @Operation(summary = "查询历史消息", description = "游标分页，before 为消息 ID；只允许访问自己的会话")
    public Result<List<AiButlerMessageVO>> listMessages(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable @Parameter(description = "会话 ID") Long sessionId,
            @RequestParam(required = false) @Parameter(description = "游标消息 ID，null 表示从最新开始") Long before,
            @RequestParam(defaultValue = "50") @Parameter(description = "每页条数") int pageSize) {
        return Result.success(aiButlerService.listMessages(sessionId, userId, before, pageSize));
    }

    @PostMapping("/chat/stream/{requestId}/cancel")
    @Operation(summary = "取消生成", description = "将 RUNNING 请求状态改为 CANCELLED；仅允许请求所属用户操作")
    public Result<Void> cancelStream(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable @Parameter(description = "请求 ID") String requestId) {
        aiButlerService.cancelRequest(requestId, userId);
        return Result.success();
    }
}
