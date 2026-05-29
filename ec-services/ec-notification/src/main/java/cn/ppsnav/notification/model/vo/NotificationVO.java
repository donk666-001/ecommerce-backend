package cn.ppsnav.notification.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 用户侧站内通知 VO
 */
@Data
public class NotificationVO {

    @Schema(description = "通知 ID")
    private Long id;

    @Schema(description = "通知类型")
    private String type;

    @Schema(description = "通知标题")
    private String title;

    @Schema(description = "通知正文")
    private String body;

    @Schema(description = "附加业务载荷")
    private Map<String, Object> payload;

    @Schema(description = "是否已读")
    private Boolean isRead;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
