package cn.ppsnav.user.service.impl;

import cn.ppsnav.user.mapper.RoleMapper;
import cn.ppsnav.user.model.entity.Role;
import cn.ppsnav.user.service.RoleService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色服务实现类
 */
@Slf4j
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {

    @Override
    public Role getByCode(Long code) {
        return lambdaQuery()
                .eq(Role::getCode, code)
                .one();
    }

    @Override
    public List<Role> getRolesByUserId(Long userId) {
        return baseMapper.getRolesByUserId(userId);
    }
}
