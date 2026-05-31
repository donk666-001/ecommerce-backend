package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.SendProductCsMessageRequest;
import cn.ppsnav.product.service.ProductCustomerServiceSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

import java.security.Principal;
import java.util.Map;

/**
 * 商品客服 WebSocket 控制器（STOMP over WebSocket）
 * 
 * 端点：/ws/product-cs
 * 订阅：/user/topic/product-cs/{sessionId}
 * 发送：/app/cs/{sessionId}/send
 */
@Tag(name = "商品客服 WebSocket", description = "基于 STOMP 的实时消息推送")
@Controller
@RequiredArgsConstructor
public class ProductCustomerServiceWsController {

    private final ProductCustomerServiceSessionService sessionService;

    /**
     * 用户发送消息到商品客服
     * 
     * @param sessionId 会话ID
     * @param request 消息请求
     * @param principal 当前用户（由 StompChannelInterceptor 设置）
     * @return 处理结果
     */
    @Operation(summary = "发送消息到商品客服（WebSocket）",
            description = "通过 STOMP 发送消息，自动保存到数据库并推送给用户")
    @MessageMapping("/cs/{sessionId}/send")
    @SendToUser("/topic/product-cs/{sessionId}")
    public Map<String, Object> sendMessage(
            @DestinationVariable Long sessionId,
            @Payload @Validated SendProductCsMessageRequest request,
            Principal principal) {
        
        // 从 Principal 获取用户ID
        Long userId = Long.parseLong(principal.getName());
        
        // 处理消息
        return sessionService.processMessage(sessionId, userId, request.getContent());
    }
}
