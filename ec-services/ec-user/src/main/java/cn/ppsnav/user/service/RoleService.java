package cn.ppsnav.user.service;

import cn.ppsnav.user.model.entity.Role;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 角色服务接口
 */
public interface RoleService extends IService<Role> {

    /**
     * 根据角色代码查询角色
     * @param code 角色代码
     * @return 角色
     */
    Role getByCode(Long code);
}
