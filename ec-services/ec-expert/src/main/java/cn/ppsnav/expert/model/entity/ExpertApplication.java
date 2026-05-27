package cn.ppsnav.expert.model.entity;

import cn.ppsnav.expert.model.entity.vo.Attachment;
import cn.ppsnav.expert.model.entity.vo.BasicInfo;
import cn.ppsnav.expert.model.enums.ApplicationStatus;
import cn.ppsnav.expert.model.enums.RoleType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 专家认证申请实体
 */
@Data
@Entity
@Table(name = "expert_application")
@TableName(value = "expert_application", autoResultMap = true)
public class ExpertApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    @TableField("user_id")
    private Long userId;

    /** 申请认证的专家类型 */
    @Enumerated(EnumType.STRING)
    @Column(name = "role_type", nullable = false, length = 20)
    @TableField("role_type")
    private RoleType roleType;

    /** 基本信息（JSON 存储） */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "basic_info", nullable = false, columnDefinition = "json")
    @TableField(value = "basic_info", typeHandler = JacksonTypeHandler.class)
    private BasicInfo basicInfo;

    /** 资质附件列表（JSON 存储） */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attachments", nullable = false, columnDefinition = "json")
    @TableField(value = "attachments", typeHandler = JacksonTypeHandler.class)
    private List<Attachment> attachments;

    /** 申请状态 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @Column(name = "reject_reason", columnDefinition = "TEXT")
    @TableField("reject_reason")
    private String rejectReason;

    @Column(name = "reject_suggestion", columnDefinition = "TEXT")
    @TableField("reject_suggestion")
    private String rejectSuggestion;

    @Column(name = "review_admin_id")
    @TableField("review_admin_id")
    private Long reviewAdminId;

    @Column(name = "reviewed_at")
    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "agreement_version", length = 20)
    @TableField("agreement_version")
    private String agreementVersion;

    @Column(name = "signed_at")
    @TableField("signed_at")
    private LocalDateTime signedAt;

    @Column(name = "activated_at")
    @TableField("activated_at")
    private LocalDateTime activatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
