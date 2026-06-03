package cn.ppsnav.ai.model.vo.butler;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 管家消息 VO（历史消息列表用）
 */
@Data
@Schema(description = "AI 管家消息")
public class AiButlerMessageVO {

    @Schema(description = "消息 ID")
    private Long messageId;

    @Schema(description = "请求 ID")
    private String requestId;

    @Schema(description = "角色：USER / ASSISTANT / SYSTEM")
    private String role;

    @Schema(description = "内容类型：TEXT / SLEEP_ANALYSIS / WELLNESS_PLAN / HANDOFF / ERROR")
    private String contentType;

    @Schema(description = "状态：GENERATING / COMPLETED / INTERRUPTED / FAILED")
    private String status;

    @Schema(description = "纯文本内容")
    private String content;

    @Schema(description = "结构化数据 JSON（卡片、引用、操作）")
    private String structuredJson;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
