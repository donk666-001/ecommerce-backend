package cn.ppsnav.ai.model.dto.butler;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 创建 AI 管家会话请求（userId 由服务端从 X-User-Id 注入，不由前端传）
 */
@Data
@Schema(description = "创建会话请求")
public class CreateSessionRequest {

    @Schema(description = "可选初始标题；不传时由首条消息自动生成", example = "我的健康管理")
    private String title;
}
