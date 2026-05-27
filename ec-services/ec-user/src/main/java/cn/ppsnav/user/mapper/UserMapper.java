package cn.ppsnav.user.mapper;

import cn.ppsnav.user.model.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 检查用户角色关联是否存在
     * @param userId 用户ID
     * @param roleId 角色ID
     * @return 是否存在
     */
    boolean existsUserRoleRelation(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /**
     * 插入用户角色关联关系
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     */
    void insertUserRoleRelations(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    /**
     * 删除用户角色关联
     * @param userId 用户ID
     * @param roleId 角色ID
     */
    void deleteUserRoleRelation(@Param("userId") Long userId, @Param("roleId") Long roleId);
}