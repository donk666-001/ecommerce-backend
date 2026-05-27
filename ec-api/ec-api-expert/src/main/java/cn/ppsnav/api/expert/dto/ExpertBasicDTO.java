package cn.ppsnav.api.expert.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 专家基础信息 DTO（ec-consult 创建会话时校验用）
 */
@Data
@Accessors(chain = true)
public class ExpertBasicDTO {

    private Long id;
    /** 关联的用户 ID，用于发站内通知 */
    private Long userId;
    private String realName;
    private String avatar;
    /** 专家类型 */
    private String roleType;
    /** 专家状态：approved 才可接诊 */
    private String status;
}
