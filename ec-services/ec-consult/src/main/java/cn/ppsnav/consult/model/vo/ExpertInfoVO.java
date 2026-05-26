package cn.ppsnav.consult.model.vo;

import lombok.Data;

/**
 * 专家基本信息（用于会话展示）
 */
@Data
public class ExpertInfoVO {
    private Long id;
    private String name;
    /** MinIO objectKey 或完整 URL */
    private String avatar;
    private String roleLabel;
}
