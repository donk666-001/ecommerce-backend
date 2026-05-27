package cn.ppsnav.user.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 管理员用户列表 VO
 */
@Data
@Accessors(chain = true)
public class UserAdminVO {

    /**
     * 数据库原始 ID
     */
    private Long userId;

    /**
     * 展示用 ID：U + 5 位补零，如 U00001
     */
    private String displayId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 角色码：100=管理员 200=专家 300=普通用户
     */
    private Integer roleCode;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 状态：1=正常 0=禁用 2=锁定
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
