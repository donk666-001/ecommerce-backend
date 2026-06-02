package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.util.List;

/**
 * 用户画像 DTO（供 ec-ai 通过 Feign 读取，不含完整经期明细）
 */
@Data
public class UserProfileDTO {

    /** 用户ID */
    private Long userId;

    /** 体质名称，如"阴虚体质" */
    private String constitution;

    /** 当前节气名称，如"立夏" */
    private String solarTerm;

    /** 经期阶段，如"黄体期" */
    private String menstrualPhase;

    /** 睡眠类型，如"浅睡型" */
    private String sleepType;

    /** 画像标签列表 */
    private List<String> profileTags;

    /**
     * 本次返回使用的数据维度，用于向用户说明画像来源
     * 例如：["体质测试", "节气", "经期记录", "睡眠记录"]
     */
    private List<String> usedDataDimensions;
}
