package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.CreateProductCsSessionRequest;
import cn.ppsnav.product.model.dto.SendProductCsMessageRequest;
import cn.ppsnav.product.model.vo.AgentColleagueVO;
import cn.ppsnav.product.model.vo.ProductCsMessageVO;
import cn.ppsnav.product.model.vo.ProductCsSessionListItemVO;
import cn.ppsnav.product.model.vo.ProductCsSessionVO;
import cn.ppsnav.product.service.ProductCustomerServiceSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 商品客服 REST 接口（路径前缀 /product/cs，均需登录）
 */
@Tag(name = "商品客服", description = "商品咨询会话、消息发送、关闭会话接口")
@RestController
@RequestMapping("/product/cs")
@RequiredArgsConstructor
public class ProductCustomerServiceController {

    private final ProductCustomerServiceSessionService sessionService;

    /**
     * 获取商城侧可咨询客服列表
     */
    @Operation(summary = "获取客服列表", description = "获取店铺客服人员及在线状态")
    @GetMapping("/agents")
    public Result<List<AgentColleagueVO>> listAgents() {
        return Result.success(sessionService.listAgents());
    }

    /**
     * 创建或获取会话（同一用户+商品唯一）
     */
    @Operation(summary = "创建/获取商品客服会话",
            description = "同一用户+商品唯一会话，重复调用返回已有会话 + 最近50条消息")
    @PostMapping("/sessions")
    public Result<ProductCsSessionVO> createSession(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated CreateProductCsSessionRequest req) {
        return Result.success(sessionService.getOrCreateSession(userId, req.getProductId()));
    }

    /**
     * 查询会话列表
     */
    @Operation(summary = "查询会话列表", 
            description = "按最后消息时间倒序，可按 status 筛选（WAITING/CHATTING/CLOSED）")
    @GetMapping("/sessions")
    public Result<List<ProductCsSessionListItemVO>> listSessions(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "状态筛选：WAITING / CHATTING / CLOSED")
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(sessionService.listSessions(userId, status, page, pageSize));
    }

    /**
     * 查询历史消息（游标分页）
     */
    @Operation(summary = "查询历史消息",
            description = "before 为消息 ID，取更早消息；空则从最新开始")
    @GetMapping("/sessions/{id}/messages")
    public Result<List<ProductCsMessageVO>> getMessages(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "游标：只取 ID < before 的消息") 
            @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "50") int pageSize) {
        return Result.success(sessionService.getHistory(id, before, pageSize));
    }

    /**
     * HTTP 降级发消息（WebSocket 不可用时）
     */
    @Operation(summary = "发送消息（HTTP 降级）", 
            description = "优先使用 WebSocket，此接口为降级兜底")
    @PostMapping("/sessions/{id}/messages")
    public Result<Map<String, Object>> sendMessage(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated SendProductCsMessageRequest req) {
        return Result.success(sessionService.processMessage(id, userId, req.getContent()));
    }

    /**
     * 关闭会话
     */
    @Operation(summary = "关闭会话", 
            description = "状态变 CLOSED，STOMP 推送关闭事件")
    @PostMapping("/sessions/{id}/close")
    public Result<Void> close(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        sessionService.closeSession(id, userId);
        return Result.success();
    }
}
