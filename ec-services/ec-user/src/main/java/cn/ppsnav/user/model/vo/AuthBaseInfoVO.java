package cn.ppsnav.user.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Set;

/**
 * 注册成功响应 VO，返回给前端的用户基本信息
 */
@Data
@Accessors(chain = true)
public class AuthBaseInfoVO {

    /** 用户 ID */
    private Long id;

    /** 用户名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 权限列表 */
    private Set<Integer> privileges;
}