package cn.ppsnav.expert.model.vo;

import cn.ppsnav.expert.model.entity.vo.Attachment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理员端：认证申请详情 VO（含手机号）
 */
@Data
public class AdminApplicationVO {

    @Schema(description = "申请 ID")
    private Long id;

    @Schema(description = "申请状态", example = "SUBMITTED")
    private String status;

    @Schema(description = "申请角色类型", example = "DOCTOR")
    private String roleType;

    @Schema(description = "申请用户 ID")
    private Long userId;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "个人简介")
    private String bio;

    @Schema(description = "手机号（Feign 从 ec-user 获取）")
    private String phone;

    @Schema(description = "邮箱（Feign 从 ec-user 获取）")
    private String email;

    @Schema(description = "上传的附件列表")
    private List<Attachment> attachments;

    @Schema(description = "驳回原因")
    private String rejectReason;

    @Schema(description = "驳回建议")
    private String rejectSuggestion;

    @Schema(description = "申请提交时间")
    private LocalDateTime createdAt;

    @Schema(description = "审核时间")
    private LocalDateTime reviewedAt;

    @Schema(description = "签约协议版本")
    private String agreementVersion;

    @Schema(description = "签约时间")
    private LocalDateTime signedAt;

    @Schema(description = "开通时间")
    private LocalDateTime activatedAt;
}
