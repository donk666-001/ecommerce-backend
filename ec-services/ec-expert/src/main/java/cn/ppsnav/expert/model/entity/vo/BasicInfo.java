package cn.ppsnav.expert.model.entity.vo;

import lombok.Data;

/**
 * 专家认证申请基本信息（存入 expert_application.basic_info JSON 列）
 * 注：身份核验通过上传证件图片由管理员人工核查，不存储证件号
 */
@Data
public class BasicInfo {

    /** 真实姓名 */
    private String realName;
    /** 个人简介 */
    private String bio;
}
