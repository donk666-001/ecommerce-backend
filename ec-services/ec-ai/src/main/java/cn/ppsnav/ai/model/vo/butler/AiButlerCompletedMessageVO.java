package cn.ppsnav.ai.model.vo.butler;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * AI 管家完成消息 VO（SSE message.completed 事件的 data 结构）
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AI 管家完成消息")
public class AiButlerCompletedMessageVO {

    @Schema(description = "消息 ID")
    private Long messageId;

    @Schema(description = "意图类型")
    private String intent;

    @Schema(description = "纯文本回复内容")
    private String content;

    @Schema(description = "结构化卡片列表")
    private List<Object> cards;

    @Schema(description = "引用来源列表")
    private List<Object> citations;

    @Schema(description = "可操作动作列表（如跳转咨询）")
    private List<Object> actions;

    @Schema(description = "本次使用的数据维度", example = "[\"睡眠记录\", \"体质画像\", \"当前节气\"]")
    private List<String> usedDataDimensions;

    @Schema(description = "免责声明", example = "仅供日常养生参考，不替代专业医疗建议")
    private String disclaimer;
}
