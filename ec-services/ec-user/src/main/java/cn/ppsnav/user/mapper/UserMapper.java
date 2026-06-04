package cn.ppsnav.user.mapper;

import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.UserAdminVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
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

    /**
     * 根据角色码查询用户列表（供启动同步客服资料使用）
     */
    @Select("SELECT u.* FROM `user` u " +
            "JOIN user_role ur ON u.id = ur.user_id " +
            "JOIN `role` r ON ur.role_id = r.id " +
            "WHERE r.code = #{roleCode} AND u.deleted_at IS NULL")
    List<User> getUsersByRoleCode(@Param("roleCode") int roleCode);

    /**
     * 管理员分页搜索用户（连角色表），返回 UserAdminVO
     */
    Page<UserAdminVO> listUsersAdmin(Page<UserAdminVO> page,
                                     @Param("keyword") String keyword,
                                     @Param("searchId") Long searchId,
                                     @Param("userCodeKeyword") String userCodeKeyword,
                                     @Param("status") Integer status,
                                     @Param("roleCode") Integer roleCode,
                                     @Param("orderBy") String orderBy,
                                     @Param("dateStart") LocalDateTime dateStart,
                                     @Param("dateEnd") LocalDateTime dateEnd);
}
