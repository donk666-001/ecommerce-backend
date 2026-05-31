package cn.ppsnav.product.model.entity;

import cn.ppsnav.product.model.enums.AgentRole;
import cn.ppsnav.product.model.enums.AgentStatus;
import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 客服人员实体（客服工作台用户）
 */
@Data
@Entity
@Table(name = "customer_service_agent")
@TableName("customer_service_agent")
public class CustomerServiceAgent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 关联的用户ID */
    @Column(name = "user_id", nullable = false, unique = true)
    @TableField("user_id")
    private Long userId;

    /** 客服姓名/昵称 */
    @Column(name = "agent_name", nullable = false, length = 50)
    @TableField("agent_name")
    private String agentName;

    /** 职能类型 */
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    @TableField("role")
    private AgentRole role;

    /** 工作状态 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @TableField("status")
    private AgentStatus status = AgentStatus.OFF;

    /** 最大同时接待数 */
    @Column(name = "max_sessions", nullable = false)
    @TableField("max_sessions")
    private Integer maxSessions = 5;

    /** 当前接待数 */
    @Column(name = "current_sessions", nullable = false)
    @TableField("current_sessions")
    private Integer currentSessions = 0;

    /** 今日已接待数 */
    @Column(name = "today_served", nullable = false)
    @TableField("today_served")
    private Integer todayServed = 0;

    /** 今日消息数 */
    @Column(name = "today_messages", nullable = false)
    @TableField("today_messages")
    private Integer todayMessages = 0;

    /** 平均首响时间（秒） */
    @Column(name = "avg_first_response", precision = 10, scale = 2)
    @TableField("avg_first_response")
    private BigDecimal avgFirstResponse;

    /** 创建时间 */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
