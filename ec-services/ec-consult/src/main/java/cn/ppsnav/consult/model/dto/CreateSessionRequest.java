package cn.ppsnav.consult.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建咨询会话请求
 */
@Data
@Schema(description = "创建咨询会话请求")
public class CreateSessionRequest {
    @NotNull
    @Schema(description = "专家 ID", example = "101")
    private Long expertId;
}
