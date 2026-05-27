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
    /** 个人简介（认证时填写，卡片和详情页共用） */
    private String bio;
    /** 最后活跃时间（ISO-8601） */
    private String lastActiveAt;
    /** 当前是否在线（STOMP 连接活跃）；由消费方 ec-expert 调用 ec-consult 内部接口填充 */
    private Boolean isOnline;
}
