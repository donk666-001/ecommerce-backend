package cn.ppsnav.user.service;

import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.user.model.dto.ChangePasswordDTO;
import cn.ppsnav.user.model.dto.LoginDTO;
import cn.ppsnav.user.model.dto.UpdateProfileDTO;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
import cn.ppsnav.user.model.vo.UserAdminVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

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

    void changePassword(Long userId, ChangePasswordDTO dto);

    /**
     * 上传并更新当前用户头像。
     *
     * @param userId 当前登录用户 ID
     * @param file   头像文件
     * @return 可通过网关访问的头像路径
     */
    String updateAvatar(Long userId, MultipartFile file);

    /**
     * 读取已上传头像文件。
     *
     * @param filename 文件名
     * @return 文件资源
     */
    Resource loadAvatar(String filename);

    /**
     * 获取头像文件 Content-Type。
     *
     * @param filename 文件名
     * @return MIME 类型
     */
    String getAvatarContentType(String filename);

    /**
     * 根据角色码查询用户列表（供内部服务 Feign 调用）
     *
     * @param roleCode 角色码（如 400=客服）
     * @return 该角色的用户列表
     */
    List<UserInfoDTO> getUsersByRoleCode(int roleCode);

    /**
     * 更新用户角色权限（供内部服务 Feign 调用）
     * @param userId 目标用户 ID
     * @param dto 包含 remove（要移除的权限码）和 add（要添加的权限码）
     */
    void updatePrivileges(Long userId, UpdatePrivilegesDTO dto);

    /**
     * （管理员）分页搜索用户列表
     *
     * @param keyword 搜索词（模糊匹配 username / nickname / email，支持 U00001 用户编号），null 或空则查全部
     * @param page 页码
     * @param size 每页条数
     * @param status 账号状态（0=禁用，1=启用，2=锁定）
     * @param roleCode 角色码（100=管理员，200=专家，300=普通用户）
     * @param orderBy 注册时间排序（desc/asc）
     * @param date 注册日期 yyyy-MM-dd
     * @return 分页 UserAdminVO
     */
    Page<UserAdminVO> listUsersAdmin(String keyword, int page, int size,
                                     Integer status, Integer roleCode,
                                     String orderBy, String date);

    /**
     * （管理员）修改用户角色：先清空旧角色，再分配新角色
     *
     * @param userId   目标用户 ID
     * @param roleCode 新角色码（100=管理员 200=专家 300=普通用户）
     */
    void updateUserRole(Long userId, Integer roleCode);

    /**
     * （管理员）修改用户状态
     *
     * @param userId 目标用户 ID
     * @param status 新状态（0=禁用 1=正常 2=锁定）
     */
    void updateUserStatus(Long userId, Integer status);

    /**
     * （管理员）用户统计：平台总用户数 + 今日新增
     *
     * @return { "total": 总数, "todayNew": 今日新增数 }
     */
    Map<String, Long> getUserStats();
}
