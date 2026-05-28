package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日作息建议表
 * 核心：将整天流程存入一个字段（routine_flow_json）
 */
/**
 * 每日作息建议表。
 * 对应数据库表：daily_routine_advice
 * 用于存储某一天的作息建议配置、内容及展示顺序。
 */
@Data
@Entity
@Table(name = "daily_routine_advice", indexes = {
        @Index(name = "idx_dra_user_id", columnList = "user_id"),
        @Index(name = "idx_dra_advice_date", columnList = "advice_date"),
        @Index(name = "idx_dra_user_date", columnList = "user_id,advice_date")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_dra_user_date", columnNames = {"user_id", "advice_date"})
})
@TableName("daily_routine_advice")
public class DailyRoutineAdvice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 建议生效日期 */
    @Column(name = "advice_date", nullable = false)
    private LocalDate adviceDate;

    /** 标题：例如“今日作息建议” */
    @Column(name = "title", nullable = false, length = 100)
    private String title = "今日作息建议";

    /**
     * 整天流程（JSON）
     * 示例：
     * [
     *   {"time":"06:30","content":"寅时末起床，温水一杯","done":false},
     *   {"time":"12:30","content":"午时小憩20分钟（养心）","done":false}
     * ]
     */
    @Lob
    @Column(name = "routine_flow_json", nullable = false, columnDefinition = "TEXT")
    private String routineFlowJson;

    /** 建议说明 */
    @Column(name = "summary", length = 500)
    private String summary;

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
