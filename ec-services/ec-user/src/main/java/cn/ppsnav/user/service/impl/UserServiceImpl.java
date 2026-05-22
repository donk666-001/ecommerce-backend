package cn.ppsnav.user.service.impl;

import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.enums.ErrorCode;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.user.mapper.UserMapper;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.entity.Role;
import cn.ppsnav.user.model.vo.RegisterVO;
import cn.ppsnav.user.service.UserService;
import cn.ppsnav.user.service.RoleService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    /**
     * 密码加密器
     */
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 角色服务
     */
    private final RoleService roleService;

    /**
     * 用户注册：校验唯一性 → 构建用户 → 入库 → 返回基本信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO register(UserRegisterDTO dto) {
        log.info("开始注册用户：{}", dto.getUsername());

        // 1. 校验用户名唯一（排除已软删除的记录）
        boolean usernameExists = lambdaQuery().eq(User::getUsername, dto.getUsername()).isNull(User::getDeletedAt).exists();
        if (usernameExists) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
        }

        // 2. 校验邮箱唯一
        boolean emailExists = lambdaQuery().eq(User::getEmail, dto.getEmail()).isNull(User::getDeletedAt).exists();
        if (emailExists) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS, "邮箱已被注册");
        }

        // 3. 构建用户实体，nickname 未填则默认使用 username
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());

        // 4. 保存入库（status=1、gender=0 由实体字段默认值自动填充）
        save(user);

        // 分配默认角色（普通用户）
        Role defaultRole = roleService.getByCode(300L);
        if (defaultRole != null) {
            // 获取用户ID
            Long userId = user.getId();
            Long roleId = defaultRole.getId();

            // 检查关联是否已存在
            if (!getBaseMapper().existsUserRoleRelation(userId, roleId)) {
                // 插入用户角色关联
                getBaseMapper().insertUserRoleRelations(userId, List.of(roleId));
                log.info("已为用户分配默认角色：普通用户");
            } else {
                log.info("用户已拥有该角色，跳过分配");
            }
        }

        log.info("用户注册成功，ID：{}", user.getId());

        // 5. 组装并返回注册结果 VO
        // 收集为 Set
        return new RegisterVO().setId(user.getId()).setUsername(user.getUsername()).setNickname(user.getNickname()).setPrivileges(user.getRoles().stream().map(role -> role.getId().intValue()).collect(java.util.stream.Collectors.toSet()));
    }

    /**
     * 根据用户名查询用户完整信息，供 ec-auth 通过 Feign 调用
     */
    @Override
    public UserInfoDTO getByUsername(String username) {
        // 只查未被软删除的用户
        User user = lambdaQuery().eq(User::getUsername, username).isNull(User::getDeletedAt).one();
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 映射到 DTO，包含密码哈希（ec-auth 需要用来做密码校验）
        // 从角色集合中获取第一个角色的ID作为角色标识
        UserInfoDTO dto = new UserInfoDTO().setId(user.getId()).setUsername(user.getUsername()).setPassword(user.getPassword());
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            dto.setRole(user.getRoles().iterator().next().getId().toString());
        }
        dto.setStatus(user.getStatus()).setEmail(user.getEmail()).setNickname(user.getNickname());
        return dto;
    }
}