package cn.ppsnav.api.expert.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 专家卡片 DTO（圈内首页 / 在线咨询推荐列表使用）
 */
@Data
@Accessors(chain = true)
public class ExpertCardDTO {

    private Long id;
    /** 真实姓名 */
    private String realName;
    /** 头像 objectKey（消费方自行拼 MinIO 地址） */
    private String avatar;
    /** 专家类型枚举名：DOCTOR / NUTRITIONIST / REHAB / GURU */
    private String roleType;
    /** 短简介（≤30 中文字） */
    private String bioShort;
    /** 评分 */
    private Double rating;
    /** 咨询次数 */
    private Integer consultCount;
    /** 最后活跃时间（ISO-8601） */
    private String lastActiveAt;
}
