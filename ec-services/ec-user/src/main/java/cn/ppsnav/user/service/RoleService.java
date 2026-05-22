package cn.ppsnav.user.service;

import cn.ppsnav.user.model.entity.Role;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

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

    /**
     * 根据用户ID获取用户的所有角色
     * @param userId 用户ID
     * @return 角色列表
     */
    List<Role> getRolesByUserId(Long userId);
}
