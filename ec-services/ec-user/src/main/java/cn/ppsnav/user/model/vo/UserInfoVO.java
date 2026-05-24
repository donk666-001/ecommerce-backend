package cn.ppsnav.user.model.vo;

import cn.ppsnav.user.model.entity.User;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息 VO
 */
@Data
@Accessors(chain = true)
public class UserInfoVO {

    /**
     * 用户ID
     */
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 性别：0-未知，1-男，2-女
     */
    private Integer gender;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 状态：1-正常，0-禁用，2-锁定
     */
    private Integer status;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 角色代码列表
     */
    private List<Long> roleCodes;

    public UserInfoVO() {
    }

    public UserInfoVO(@NotNull User user) {
        this.setId(user.getId());
        this.setUsername(user.getUsername());
        this.setNickname(user.getNickname());
        this.setAvatar(user.getAvatar());
        this.setGender(user.getGender());
        this.setEmail(user.getEmail());
        this.setPhone(user.getPhone());
        this.setStatus(user.getStatus());
        this.setLastLoginTime(user.getLastLoginTime());
        this.setCreatedAt(user.getCreatedAt());
        this.setUpdatedAt(user.getUpdatedAt());
        // 注意：这里先不设置 roles 和 roleCodes
        // 因为构造函数只传了 user 对象，没有角色信息
    }
}

