package cn.ppsnav.ai.model.dto.butler;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * AI 管家流式对话请求
 */
@Data
@Schema(description = "流式对话请求")
public class AiButlerChatStreamRequest {

    @NotNull(message = "sessionId 不能为空")
    @Schema(description = "会话 ID", example = "1001")
    private Long sessionId;

    @NotBlank(message = "requestId 不能为空")
    @Schema(description = "客户端生成的 UUID，用于幂等和重连", example = "b858f51e-82ea-4200-a4f8-41c43bfa81b6")
    private String requestId;

    @NotBlank(message = "消息内容不能为空")
    @Schema(description = "用户消息内容", example = "帮我分析最近 7 天睡眠")
    private String message;

    @Schema(description = "可选上下文信息", example = "{\"page\": \"ai-butler\"}")
    private Map<String, String> context;
}
