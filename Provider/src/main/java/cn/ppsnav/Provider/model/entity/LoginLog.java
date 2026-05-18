package cn.ppsnav.Provider.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 登录日志实体类
 * 对应数据库表：login_log
 */
@Entity
@Table(name = "login_log", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_login_time", columnList = "login_time"),
        @Index(name = "idx_username", columnList = "username"),
        @Index(name = "idx_ip", columnList = "ip")
})
@Data
public class LoginLog {

    /**
     * 日志ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 用户ID（关联 user 表）
     */
    @Column(name = "user_id")
    private Long userId;

    /**
     * 用户名
     */
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    /**
     * 登录类型：1-账号密码，2-手机验证码，3-邮箱验证码，4-第三方登录
     */
    @Column(name = "login_type", nullable = false)
    private Integer loginType;

    /**
     * 登录状态：0-失败，1-成功，2-锁定，3-禁用
     */
    @Column(name = "status", nullable = false)
    private Integer status;

    /**
     * 登录IP地址
     */
    @Column(name = "ip", nullable = false, length = 50)
    private String ip;

    /**
     * 登录地点（根据IP解析）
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
     * 失败原因（登录失败时记录）
     */
    @Column(name = "fail_reason", length = 200)
    private String failReason;

    /**
     * 登录时间（自动填充）
     */
    @CreationTimestamp
    @Column(name = "login_time", nullable = false, updatable = false)
    private LocalDateTime loginTime;

    /**
     * 判断登录是否成功
     */
    public boolean isSuccess() {
        return this.status == 1;
    }
}
