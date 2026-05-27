package cn.ppsnav.api.ai.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * AI 对话消息单条（user / assistant 角色）
 */
@Data
@Accessors(chain = true)
public class AiMessageDTO {

    /** 角色：user / assistant */
    private String role;
    /** 消息内容 */
    private String content;
}
