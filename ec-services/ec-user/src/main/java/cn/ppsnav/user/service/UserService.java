package cn.ppsnav.user.service;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.RegisterVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import com.baomidou.mybatisplus.extension.service.IService;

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
    RegisterVO register(UserRegisterDTO dto);

    /**
     * 获取当前用户信息
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    UserInfoVO getUserInfo(Long userId);

    /**
     * 根据用户名查询用户信息（供 ec-auth Feign 调用）
     *
     * @param username 用户名
     * @return 用户完整信息（含密码哈希、角色）
     */
    UserInfoDTO getByUsername(String username);
}