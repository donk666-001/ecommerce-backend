package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 作息建议表。
 * 对应数据库表：routine_advice
 * 用于存储用户某一天的完整作息建议时间线、摘要及适用节气。
 */
@Data
@Entity
@Table(name = "routine_advice", indexes = {
        @Index(name = "idx_routine_user_id", columnList = "user_id"),
        @Index(name = "idx_routine_advice_date", columnList = "advice_date"),
        @Index(name = "idx_routine_user_date", columnList = "user_id,advice_date")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_routine_user_date", columnNames = {"user_id", "advice_date"})
})
@TableName("routine_advice")
public class RoutineAdvice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "advice_date", nullable = false)
    private LocalDate adviceDate;

    @Column(name = "solar_term_name", length = 30)
    private String solarTermName;

    @Column(name = "summary", length = 255)
    private String summary;

    /**
     * 当日完整作息流程（核心字段）
     * JSON 数组字符串，示例：
     * [
     *   {"time":"06:30","title":"寅时末起床","detail":"温水一杯"},
     *   {"time":"12:30","title":"午时小憩","detail":"20分钟"}
     * ]
     */
    @Lob
    @Column(name = "daily_timeline_json", nullable = false, columnDefinition = "TEXT")
    private String dailyTimelineJson;

    @Column(name = "status", nullable = false)
    private Integer status = 1;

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
