package cn.ppsnav.user.service;

import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.user.model.dto.LoginDTO;
import cn.ppsnav.user.model.dto.UpdateProfileDTO;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

/**
 * 用户业务接口
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册，保存用户数据并返回基本信息
     *
     * @param dto 注册请求参数
     * @return 注册成功的用户基本信息（id、username、nickname）
     */
    AuthBaseInfoVO register(UserRegisterDTO dto);
    Response.Stream<AuthBaseInfoVO> login(@Valid LoginDTO dto);

    /**
     * 获取当前用户信息
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    Response.Stream<UserInfoVO> getUserInfo(Long userId);

    Response.Stream<AuthBaseInfoVO> refresh(Long userId);

    /**
     * 根据用户名查询用户信息（供内部服务 Feign 调用）
     *
     * @param username 用户名
     * @return 用户完整信息（含密码哈希、角色）
     */
    UserInfoDTO getByUsername(String username);

    /**
     * 根据 ID 查询用户信息（供内部服务 Feign 调用）
     *
     * @param userId 用户ID
     * @return 用户基础信息
     */
    UserInfoDTO getUserById(Long userId);

    /**
     * 更新用户昵称与性别（null 字段跳过不更新）
     *
     * @param userId 目标用户 ID
     * @param dto    昵称 + 性别（均可选）
     */
    void updateProfile(Long userId, UpdateProfileDTO dto);

    /**
     * 更新用户角色权限（供内部服务 Feign 调用）
     * @param userId 目标用户 ID
     * @param dto 包含 remove（要移除的权限码）和 add（要添加的权限码）
     */
    void updatePrivileges(Long userId, UpdatePrivilegesDTO dto);
}