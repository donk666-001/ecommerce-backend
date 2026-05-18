package cn.ppsnav.Provider.service.Impl;

import cn.ppsnav.Provider.model.dto.User.RegisterDTO;
import cn.ppsnav.Provider.model.entity.User;
import cn.ppsnav.Provider.model.vo.UserBaseInfoVO;
import cn.ppsnav.Provider.repository.User.UserMapper;
import cn.ppsnav.Provider.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    
    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    /**
     * 用户注册
     * @param registerDTO 注册信息
     * @return 注册成功的用户ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserBaseInfoVO register(RegisterDTO registerDTO) {
        log.info("开始注册用户：{}", registerDTO.getUsername());
        
        // 1. 检查用户名是否已存在
        LambdaQueryWrapper<User> usernameWrapper = new LambdaQueryWrapper<>();
        usernameWrapper.eq(User::getUsername, registerDTO.getUsername());
        if (userMapper.selectCount(usernameWrapper) > 0) {
            throw new RuntimeException("用户名已存在");
        }
        
        // 2. 检查邮箱是否已存在
        LambdaQueryWrapper<User> emailWrapper = new LambdaQueryWrapper<>();
        emailWrapper.eq(User::getEmail, registerDTO.getEmail());
        if (userMapper.selectCount(emailWrapper) > 0) {
            throw new RuntimeException("邮箱已被注册");
        }
        
        // 3. 创建新用户
        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(passwordEncoder.encode(registerDTO.getPassword())); // BCrypt加密
        user.setEmail(registerDTO.getEmail());
        user.setNickname(registerDTO.getNickname() != null ? registerDTO.getNickname() : registerDTO.getUsername());
        user.setStatus(1); // 正常状态
        user.setGender(0); // 未知

        // 注册信息
        log.info("注册信息：{}", user);
        
        // 4. 保存用户
        int result = userMapper.insert(user);
        if (result <= 0) {
            throw new RuntimeException("注册失败，请稍后重试");
        }
        
        log.info("用户注册成功，用户ID：{}", user.getId());
        return new UserBaseInfoVO().setId(user.getId()).setUsername(user.getUsername()).setNickname(user.getNickname());
    }
    
    /**
     * 根据用户名查询用户
     * @param username 用户名
     * @return 用户实体
     */
    @Override
    public User findByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return userMapper.selectOne(wrapper);
    }
}
