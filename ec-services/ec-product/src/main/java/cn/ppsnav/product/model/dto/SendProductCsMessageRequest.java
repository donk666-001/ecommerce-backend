package cn.ppsnav.product.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送商品客服消息请求
 */
@Data
@Schema(description = "发送商品客服消息请求")
public class SendProductCsMessageRequest {

    @NotBlank(message = "消息内容不能为空")
    @Schema(description = "消息内容", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;
}
