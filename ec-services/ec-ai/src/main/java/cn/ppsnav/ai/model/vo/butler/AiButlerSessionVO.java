package cn.ppsnav.ai.model.vo.butler;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 管家会话 VO
 */
@Data
@Schema(description = "AI 管家会话")
public class AiButlerSessionVO {

    @Schema(description = "会话 ID", example = "1001")
    private Long sessionId;

    @Schema(description = "会话标题", example = "新对话")
    private String title;

    @Schema(description = "状态：ACTIVE / ARCHIVED")
    private String status;

    @Schema(description = "最近消息时间")
    private LocalDateTime lastMessageAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
