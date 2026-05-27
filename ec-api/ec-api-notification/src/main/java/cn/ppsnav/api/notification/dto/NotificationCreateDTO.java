package cn.ppsnav.api.notification.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Map;

/**
 * 发站内通知请求 DTO（ec-consult / ec-expert 调用）
 */
@Data
@Accessors(chain = true)
public class NotificationCreateDTO {

    /** 接收人用户 ID */
    private Long userId;
    /** 通知类型，见 §10.2：expert.approved / consult.transfer_request 等 */
    private String type;
    /** 通知标题 */
    private String title;
    /** 通知正文 */
    private String body;
    /** 附加载荷，如 { "applicationId": 555 } */
    private Map<String, Object> payload;
}
