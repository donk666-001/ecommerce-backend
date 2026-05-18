package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 操作日志实体类
 * 对应数据库表：operation_log
 */
@Entity
@Table(name = "operation_log", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_operation_time", columnList = "operation_time"),
        @Index(name = "idx_module", columnList = "module"),
        @Index(name = "idx_ip", columnList = "ip")
})
@Data
public class OperationLog {

    /**
     * 日志ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 操作用户ID（关联 user 表，可为空表示系统操作）
     */
    @Column(name = "user_id")
    private Long userId;

    /**
     * 操作用户名（冗余字段，方便查询，避免联表）
     */
    @Column(name = "username", length = 50)
    private String username;

    /**
     * 操作模块（如：用户管理、订单管理）
     */
    @Column(name = "module", nullable = false, length = 50)
    private String module;

    /**
     * 操作类型（如：新增、修改、删除、查询、登录、登出）
     */
    @Column(name = "operation_type", nullable = false, length = 20)
    private String operationType;

    /**
     * 操作描述（如：创建新用户、修改订单状态）
     */
    @Column(name = "description", length = 200)
    private String description;

    /**
     * 请求方法（如：GET、POST、PUT、DELETE）
     */
    @Column(name = "request_method", length = 10)
    private String requestMethod;

    /**
     * 请求URL
     */
    @Column(name = "request_url", length = 500)
    private String requestUrl;

    /**
     * 请求参数（JSON格式，可能较大）
     */
    @Column(name = "request_params", columnDefinition = "TEXT")
    private String requestParams;

    /**
     * 响应结果（JSON格式，记录关键信息）
     */
    @Column(name = "response_result", columnDefinition = "TEXT")
    private String responseResult;

    /**
     * 操作IP地址
     */
    @Column(name = "ip", length = 50)
    private String ip;

    /**
     * 操作地点（根据IP解析）
     */
    @Column(name = "location", length = 100)
    private String location;

    /**
     * 浏览器信息（User-Agent）
     */
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    /**
     * 操作系统信息
     */
    @Column(name = "os_info", length = 100)
    private String osInfo;

    /**
     * 操作耗时（毫秒）
     */
    @Column(name = "cost_time")
    private Long costTime;

    /**
     * 操作状态：0-失败，1-成功
     */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /**
     * 错误信息（操作失败时记录）
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * 操作时间（自动填充）
     */
    @CreationTimestamp
    @Column(name = "operation_time", nullable = false, updatable = false)
    private LocalDateTime operationTime;

    /**
     * 判断操作是否成功
     */
    public boolean isSuccess() {
        return this.status == 1;
    }
}
