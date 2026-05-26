package cn.ppsnav.consult.controller;

import cn.ppsnav.consult.model.dto.SendMessageRequest;
import cn.ppsnav.consult.service.ConsultSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * STOMP WebSocket 消息处理器
 * 客户端发送到 /app/consult.send，此方法处理并调用 processMessage
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ConsultWsController {

    private final ConsultSessionService consultSessionService;

    @MessageMapping("consult.send")
    public void handleSend(SendMessageRequest req, Principal principal) {
        if (principal == null) {
            log.warn("STOMP handleSend: 无 Principal（未认证），忽略");
            return;
        }
        Long userId = Long.parseLong(principal.getName());
        consultSessionService.processMessage(req.getSessionId(), userId, req.getContent());
    }
}
