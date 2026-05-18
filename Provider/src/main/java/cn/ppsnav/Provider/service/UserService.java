package cn.ppsnav.Provider.service;

import cn.ppsnav.Provider.model.dto.User.RegisterDTO;
import cn.ppsnav.Provider.model.entity.User;
import cn.ppsnav.Provider.model.vo.UserBaseInfoVO;

/**
 * 用户服务接口
 */
public interface UserService {
    
    /**
     * 用户注册
     * @param registerDTO 注册信息
     * @return 注册成功的用户ID
     */
    UserBaseInfoVO register(RegisterDTO registerDTO);
    
    /**
     * 根据用户名查询用户
     * @param username 用户名
     * @return 用户实体
     */
    User findByUsername(String username);
}
