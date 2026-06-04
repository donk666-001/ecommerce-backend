package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.service.CustomerWorkbenchService;
import cn.ppsnav.product.model.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 客服工作台 REST 接口（路径前缀 /customer/workbench，均需登录且为客服角色）
 */
@Tag(name = "客服工作台", description = "客服会话管理、排队队列、历史会话、统计数据等接口")
@RestController
@RequestMapping("/customer/workbench")
@RequiredArgsConstructor
public class CustomerWorkbenchController {

    private final CustomerWorkbenchService workbenchService;

    /**
     * 获取当前客服的会话列表
     */
    @Operation(summary = "获取会话列表", description = "获取当前客服正在接待的会话列表")
    @GetMapping("/sessions")
    public Result<List<CustomerWorkbenchSessionVO>> getSessions(
            @RequestHeader("X-User-Id") Long agentId) {
        return Result.success(workbenchService.getSessions(agentId));
    }

    /**
     * 获取单个会话详情
     */
    @Operation(summary = "获取会话详情", description = "获取指定会话的详细信息，包含消息历史")
    @GetMapping("/sessions/{sessionId}")
    public Result<CustomerWorkbenchSessionVO> getSessionDetail(
            @PathVariable String sessionId,
            @RequestHeader("X-User-Id") Long agentId) {
        return Result.success(workbenchService.getSessionDetail(agentId, sessionId));
    }

    /**
     * 发送消息
     */
    @Operation(summary = "发送消息", description = "客服向客户发送消息")
    @PostMapping("/sessions/{sessionId}/messages")
    public Result<Boolean> sendMessage(
            @PathVariable String sessionId,
            @RequestHeader("X-User-Id") Long agentId,
            @RequestBody Map<String, String> body) {
        return Result.success(workbenchService.sendMessage(sessionId, agentId, body.get("text")));
    }

    /**
     * 结束会话
     */
    @Operation(summary = "结束会话", description = "客服手动结束当前会话")
    @PostMapping("/sessions/{sessionId}/end")
    public Result<Boolean> endSession(
            @PathVariable String sessionId,
            @RequestHeader("X-User-Id") Long agentId) {
        return Result.success(workbenchService.endSession(sessionId, agentId));
    }

    /**
     * 转接会话
     */
    @Operation(summary = "转接会话", description = "将会话转接给其他客服")
    @PostMapping("/sessions/{sessionId}/transfer")
    public Result<Boolean> transferSession(
            @PathVariable String sessionId,
            @RequestHeader("X-User-Id") Long agentId,
            @RequestBody Map<String, Object> body) {
        Long targetAgentId = ((Number) body.get("targetAgentId")).longValue();
        String note = (String) body.get("note");
        return Result.success(workbenchService.transferSession(sessionId, agentId, targetAgentId, note));
    }

    /**
     * 获取排队队列
     */
    @Operation(summary = "获取排队队列", description = "获取当前等待接入的客户队列")
    @GetMapping("/queue")
    public Result<List<QueuedCustomerVO>> getQueueList() {
        return Result.success(workbenchService.getQueueList());
    }

    /**
     * 从队列接入客户
     */
    @Operation(summary = "接入排队客户", description = "从排队队列中主动接入一个客户")
    @PostMapping("/queue/accept")
    public Result<Boolean> acceptFromQueue(
            @RequestHeader("X-User-Id") Long agentId,
            @RequestBody Map<String, Integer> body) {
        return Result.success(workbenchService.acceptFromQueue(body.get("queueNum"), agentId));
    }

    /**
     * 客服主动接入指定会话（按会话ID）
     */
    @Operation(summary = "接入指定会话", description = "客服从排队队列按会话ID接入，状态变 WAITING→CHATTING")
    @PostMapping("/sessions/{sessionId}/accept")
    public Result<Boolean> acceptSession(
            @PathVariable Long sessionId,
            @RequestHeader("X-User-Id") Long agentId) {
        return Result.success(workbenchService.acceptSession(sessionId, agentId));
    }

    /**
     * 获取历史会话
     */
    @Operation(summary = "获取历史会话", description = "分页查询已结束的历史会话，支持筛选")
    @GetMapping("/history")
    public Result<Map<String, Object>> getHistorySessions(
            @RequestHeader("X-User-Id") Long agentId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int pageSize,
            @Parameter(description = "客户姓名") @RequestParam(required = false) String custName,
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        return Result.success(workbenchService.getHistorySessions(agentId, page, pageSize, 
                custName, startDate, endDate));
    }

    /**
     * 获取客服统计数据
     */
    @Operation(summary = "获取统计数据", description = "获取当前客服的今日统计数据")
    @GetMapping("/stats")
    public Result<CustomerStatsVO> getStats(
            @RequestHeader("X-User-Id") Long agentId) {
        return Result.success(workbenchService.getStats(agentId));
    }

    /**
     * 获取客服同事列表
     */
    @Operation(summary = "获取同事列表", description = "获取全店客服在线情况")
    @GetMapping("/colleagues")
    public Result<List<AgentColleagueVO>> getColleagues() {
        return Result.success(workbenchService.getColleagues());
    }

    /**
     * 更新客服状态
     */
    @Operation(summary = "更新工作状态", description = "更新当前客服的工作状态（online/break/off）")
    @PostMapping("/status")
    public Result<Boolean> updateStatus(
            @RequestHeader("X-User-Id") Long agentId,
            @RequestBody Map<String, String> body) {
        return Result.success(workbenchService.updateStatus(agentId, body.get("status")));
    }

    /**
     * 搜索商品
     */
    @Operation(summary = "搜索商品", description = "客服快速搜索商品信息，用于发送给客户")
    @GetMapping("/products/search")
    public Result<List<Map<String, Object>>> searchProducts(
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword) {
        return Result.success(workbenchService.searchProducts(keyword));
    }

    /**
     * 查询订单
     */
    @Operation(summary = "查询订单", description = "客服快速查询订单信息")
    @GetMapping("/orders/search")
    public Result<List<Map<String, Object>>> searchOrders(
            @Parameter(description = "关键词（订单号或客户名）") @RequestParam(required = false) String keyword) {
        return Result.success(workbenchService.searchOrders(keyword));
    }
}
