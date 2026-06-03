package community.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 月度打卡统计表。
 * 对应数据库表：checkin_monthly_stat
 * 用于记录用户每月完成打卡的天数和总分。
 */
@Data
@Entity
@Table(name = "checkin_monthly_stat", indexes = {
        @Index(name = "idx_cms_user_id", columnList = "user_id"),
        @Index(name = "idx_cms_month", columnList = "stat_month"),
        @Index(name = "idx_cms_user_month", columnList = "user_id,stat_month")
})
@TableName("checkin_monthly_stat")
public class CheckInMonthlyStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 统计月份，统一存该月第一天，例如 2026-06-01
     */
    @Column(name = "stat_month", nullable = false)
    private LocalDate statMonth;

    @Column(name = "completed_days", nullable = false)
    private Integer completedDays = 0;

    @Column(name = "total_score", nullable = false)
    private Integer totalScore = 0;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
