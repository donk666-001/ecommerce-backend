package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "expert_application", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_status", columnList = "status")
})
@Data
public class ExpertApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 申请人用户 ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "real_name", nullable = false, length = 50)
    private String realName;

    /** 专业领域，如：中医内科 */
    @Column(name = "specialty", nullable = false, length = 100)
    private String specialty;

    /** 职称，如：主任医师 */
    @Column(name = "title", length = 50)
    private String title;

    /** 所属机构 */
    @Column(name = "organization", length = 100)
    private String organization;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    /** 资质说明，如执业证书编号 */
    @Column(name = "qualification_desc", length = 500)
    private String qualificationDesc;

    /** 审核状态：0-审核中，1-通过，2-拒绝 */
    @Column(name = "status", nullable = false)
    private Integer status = 0;

    /** 拒绝原因，status=2 时填写 */
    @Column(name = "reject_reason", length = 500)
    private String rejectReason;

    /** 审核管理员 ID */
    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}