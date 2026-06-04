package cn.ppsnav.user.service.impl;

import cn.ppsnav.api.product.client.ProductFeignClient;
import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.api.user.dto.UserRegisterDTO;
import cn.ppsnav.common.core.enums.ResponseCode;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.common.core.util.Response;
import cn.ppsnav.user.model.dto.ChangePasswordDTO;
import cn.ppsnav.user.mapper.UserMapper;
import cn.ppsnav.user.model.dto.LoginDTO;
import cn.ppsnav.user.model.dto.UpdateProfileDTO;
import cn.ppsnav.user.model.entity.Role;
import cn.ppsnav.user.model.entity.User;
import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
import cn.ppsnav.user.model.vo.UserAdminVO;
import cn.ppsnav.user.model.vo.UserInfoVO;
import cn.ppsnav.user.service.MinioService;
import cn.ppsnav.user.service.RoleService;
import cn.ppsnav.user.service.UserService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024L;
    private static final String AVATAR_URL_PREFIX = "/users/avatar-files";
    private static final Set<String> AVATAR_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );

    /**
     * 密码加密器
     */
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 角色服务
     */
    private final RoleService roleService;
    private final MinioService minioService;
    private final ProductFeignClient productFeignClient;

    /**
     * 用户注册：校验唯一性 → 构建用户 → 入库 → 返回基本信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuthBaseInfoVO register(UserRegisterDTO dto) {
        log.info("开始注册用户：{}", dto.getUsername());

        // 1. 校验用户名唯一（排除已软删除的记录）
        boolean usernameExists = lambdaQuery().eq(User::getUsername, dto.getUsername()).isNull(User::getDeletedAt).exists();
        if (usernameExists) {
            throw new BusinessException(ResponseCode.USER_ALREADY_EXISTS);
        }

        // 2. 校验邮箱唯一
        boolean emailExists = lambdaQuery().eq(User::getEmail, dto.getEmail()).isNull(User::getDeletedAt).exists();
        if (emailExists) {
            throw new BusinessException(ResponseCode.USER_ALREADY_EXISTS, "邮箱已被注册");
        }

        // 3. 构建用户实体，nickname 未填则默认使用 username
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        // 性别由注册表单传入，未传时沿用实体默认值 0（未知）
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }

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
                user.setRoles(Set.of(defaultRole));
            } else {
                log.info("用户已拥有该角色，跳过分配");
            }
        }

        log.info("用户注册成功，ID：{}", user.getId());

        // 5. 组装并返回注册结果 VO
        // 收集为 Set
        return new AuthBaseInfoVO().setId(user.getId()).setUsername(user.getUsername()).setNickname(user.getNickname()).setPrivileges(user.getRoles().stream().map(role -> role.getCode().intValue()).collect(Collectors.toSet()));
    }

    @Override
    public Response.Stream<AuthBaseInfoVO> login(LoginDTO dto) {
        log.info("用户信息：{}", dto);
        Response.Stream<AuthBaseInfoVO> response = Response.success();

        // 非空校验
        if (dto.getUsername().isEmpty() || dto.getPassword().isEmpty()) {
            return response.paramError("用户名或密码不能为空");
        }

        // 数据库校验
        User user = lambdaQuery().eq(User::getUsername, dto.getUsername()).eq(User::getStatus, 1).one();
        if (Objects.isNull(user)) {
            return response.paramError("用户不存在");
        } else {
            // 校验密码
            if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
                return response.paramError("密码错误");
            } else {
                // 查询权限列表
                Set<Integer> roles = roleService.getRolesByUserId(user.getId()).stream().map(role -> role.getCode().intValue()).collect(Collectors.toSet());
                return response.setData(new AuthBaseInfoVO().setId(user.getId()).setUsername(user.getUsername()).setNickname(user.getNickname()).setPrivileges(roles));
            }
        }
    }

    @Override
    public Response.Stream<AuthBaseInfoVO> refresh(Long userId) {
        // 查询用户是否存在
        User user = getById(userId);
        if (Objects.isNull(user)) {
            return Response.paramError("用户不存在，清空刷新令牌");
        }

        // 查询用户权限
        Set<Integer> roles = roleService.getRolesByUserId(userId).stream().map(role -> role.getCode().intValue()).collect(Collectors.toSet());

        // 构建 VO
        AuthBaseInfoVO vo = new AuthBaseInfoVO(user);
        vo.setPrivileges(roles);

        // 构建响应
        Response.Stream<AuthBaseInfoVO> response = Response.success();
        response.setMessage("允许刷新令牌");
        response.setData(vo);
        return response;
    }


    @Override
    public Response.Stream<UserInfoVO> getUserInfo(Long userId) {
        log.info("获取用户信息，用户ID：{}", userId);
        Response.Stream<UserInfoVO> response = Response.success();

        // 获取用户信息
        User user = getById(userId);
        if (Objects.isNull(user)) {
            return response.paramError("用户不存在");
        }

        // 获取用户角色
        List<Role> userRoles = roleService.getRolesByUserId(userId);
        // 获取角色 Code 列表
        List<Long> roleCodes = userRoles.stream().map(Role::getCode).collect(Collectors.toList());

        // 构建用户信息VO
        return response.setData(new UserInfoVO(user).setRoleCodes(roleCodes));
    }

    /**
     * 根据角色码查询用户列表，供内部服务通过 Feign 调用（如 ec-product 启动同步客服资料）
     */
    @Override
    public List<UserInfoDTO> getUsersByRoleCode(int roleCode) {
        return getBaseMapper().getUsersByRoleCode(roleCode).stream()
                .map(u -> new UserInfoDTO()
                        .setId(u.getId())
                        .setUsername(u.getUsername())
                        .setNickname(u.getNickname())
                        .setEmail(u.getEmail())
                        .setAvatar(u.getAvatar())
                        .setStatus(u.getStatus())
                        .setGender(u.getGender())
                        .setPhone(u.getPhone()))
                .toList();
    }

    /**
     * 根据用户名查询用户完整信息，供内部服务通过 Feign 调用
     */
    @Override
    public UserInfoDTO getByUsername(String username) {
        // 只查未被软删除的用户
        User user = lambdaQuery().eq(User::getUsername, username).isNull(User::getDeletedAt).one();
        if (user == null) {
            throw new BusinessException(ResponseCode.USER_NOT_FOUND);
        }

        // 映射到 DTO，包含密码哈希（内部服务需要用来做密码校验）
        // 从角色集合中获取第一个角色的ID作为角色标识
        UserInfoDTO dto = new UserInfoDTO().setId(user.getId()).setUsername(user.getUsername()).setPassword(user.getPassword());
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            dto.setRole(user.getRoles().iterator().next().getId().toString());
        }
        dto.setStatus(user.getStatus()).setEmail(user.getEmail()).setNickname(user.getNickname())
                .setAvatar(user.getAvatar()).setGender(user.getGender()).setPhone(user.getPhone());
        return dto;
    }

    /**
     * 根据 ID 查询用户基础信息，供内部服务通过 Feign 调用（如 ec-consult 组装队列患者昵称）
     */
    @Override
    public UserInfoDTO getUserById(Long userId) {
        // 只查未被软删除的用户
        User user = lambdaQuery().eq(User::getId, userId).isNull(User::getDeletedAt).one();
        if (user == null) {
            throw new BusinessException(ResponseCode.USER_NOT_FOUND);
        }
        // 映射到 DTO，仅返回基础字段，不含密码哈希
        return new UserInfoDTO()
                .setId(user.getId())
                .setUsername(user.getUsername())
                .setEmail(user.getEmail())
                .setNickname(user.getNickname())
                .setAvatar(user.getAvatar())
                .setStatus(user.getStatus())
                .setGender(user.getGender())
                .setPhone(user.getPhone());
    }

    /**
     * 更新用户资料；仅更新非 null 字段，且至少有一个字段需更新。
     * 使用 LambdaUpdateWrapper 避免覆盖其他字段。
     */
    @Override
    public void updateProfile(Long userId, UpdateProfileDTO dto) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt);
        boolean hasUpdate = false;
        if (dto.getNickname() != null) {
            wrapper.set(User::getNickname, dto.getNickname().trim());
            hasUpdate = true;
        }
        if (dto.getGender() != null) {
            wrapper.set(User::getGender, dto.getGender());
            hasUpdate = true;
        }
        if (dto.getEmail() != null) {
            String email = dto.getEmail().trim();
            if (email.isBlank()) {
                throw new BusinessException(400, "邮箱不能为空");
            }
            boolean emailExists = lambdaQuery()
                    .eq(User::getEmail, email)
                    .ne(User::getId, userId)
                    .isNull(User::getDeletedAt)
                    .exists();
            if (emailExists) {
                throw new BusinessException(400, "邮箱已被使用");
            }
            wrapper.set(User::getEmail, email);
            hasUpdate = true;
        }
        if (dto.getPhone() != null) {
            String phone = dto.getPhone().trim();
            if (phone.isBlank()) {
                wrapper.set(User::getPhone, null);
            } else {
                boolean phoneExists = lambdaQuery()
                        .eq(User::getPhone, phone)
                        .ne(User::getId, userId)
                        .isNull(User::getDeletedAt)
                        .exists();
                if (phoneExists) {
                    throw new BusinessException(400, "手机号已被使用");
                }
                wrapper.set(User::getPhone, phone);
            }
            hasUpdate = true;
        }
        if (hasUpdate) {
            update(wrapper);
        }
    }

    @Override
    public void changePassword(Long userId, ChangePasswordDTO dto) {
        User user = lambdaQuery()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt)
                .one();
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "当前密码错误");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException(400, "新密码不能与当前密码相同");
        }

        boolean updated = lambdaUpdate()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt)
                .set(User::getPassword, passwordEncoder.encode(dto.getNewPassword()))
                .update();
        if (!updated) {
            throw new BusinessException(500, "密码修改失败");
        }
    }

    @Override
    public String updateAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的头像");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new BusinessException(400, "头像不能超过 5MB");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!AVATAR_CONTENT_TYPES.contains(contentType)) {
            throw new BusinessException(400, "仅支持 JPG、PNG、WEBP 或 GIF 图片");
        }

        String filename = minioService.uploadAvatar(file, userId, contentType);
        String avatarUrl = AVATAR_URL_PREFIX + "/" + filename;
        boolean updated = update(new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt)
                .set(User::getAvatar, avatarUrl));
        if (!updated) {
            throw new BusinessException(404, "用户不存在或已删除");
        }

        return avatarUrl;
    }

    @Override
    public Resource loadAvatar(String filename) {
        return minioService.loadAvatar(sanitizeAvatarFilename(filename));
    }

    @Override
    public String getAvatarContentType(String filename) {
        return minioService.getAvatarContentType(sanitizeAvatarFilename(filename));
    }

    private String sanitizeAvatarFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new BusinessException(404, "头像不存在");
        }
        String safeFilename = filename.replaceAll("[^A-Za-z0-9._-]", "");
        if (safeFilename.isBlank() || !safeFilename.equals(filename)) {
            throw new BusinessException(404, "头像不存在");
        }
        return safeFilename;
    }

    /**
     * 更新用户角色权限码，供专家审核通过时调用（remove=[300], add=[200]）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePrivileges(Long userId, UpdatePrivilegesDTO dto) {
        if (dto.getRemove() != null) {
            for (Integer code : dto.getRemove()) {
                Role role = requireRole(code);
                getBaseMapper().deleteUserRoleRelation(userId, role.getId());
            }
        }
        if (dto.getAdd() != null) {
            for (Integer code : dto.getAdd()) {
                Role role = requireRole(code);
                if (role != null && !getBaseMapper().existsUserRoleRelation(userId, role.getId())) {
                    getBaseMapper().insertUserRoleRelations(userId, List.of(role.getId()));
                }
                if (Integer.valueOf(400).equals(code)) {
                    syncCustomerServiceAgent(userId);
                }
            }
        }
    }

    private Role requireRole(Integer code) {
        Role role = roleService.getByCode(code.longValue());
        if (role == null) {
            throw new BusinessException(400, "角色不存在: " + code);
        }
        return role;
    }

    /**
     * （管理员）分页搜索用户列表
     */
    @Override
    public Page<UserAdminVO> listUsersAdmin(String keyword, int page, int size,
                                            Integer status, Integer roleCode,
                                            String orderBy, String date) {
        Page<UserAdminVO> pageReq = new Page<>(page, size);
        validateAdminUserFilters(status, roleCode);

        String searchKeyword = keyword == null ? null : keyword.trim();
        if (searchKeyword != null && searchKeyword.isBlank()) {
            searchKeyword = null;
        }
        String userCodeKeyword = buildUserCodeKeyword(searchKeyword);
        Long searchId = userCodeKeyword == null ? parseSearchId(searchKeyword) : null;

        LocalDateTime dateStart = null;
        LocalDateTime dateEnd = null;
        if (date != null && !date.isBlank()) {
            try {
                LocalDate day = LocalDate.parse(date);
                dateStart = day.atStartOfDay();
                dateEnd = day.plusDays(1).atStartOfDay();
            } catch (DateTimeParseException e) {
                throw new BusinessException(400, "无效的日期筛选：" + date);
            }
        }

        String normalizedOrder = "asc".equalsIgnoreCase(orderBy) ? "asc" : "desc";
        Page<UserAdminVO> result = getBaseMapper().listUsersAdmin(
                pageReq,
                userCodeKeyword == null ? searchKeyword : null,
                searchId,
                userCodeKeyword,
                status,
                roleCode,
                normalizedOrder,
                dateStart,
                dateEnd);
        // 生成展示用 ID：U + 5 位补零（如 U00001）
        result.getRecords().forEach(vo ->
                vo.setDisplayId("U" + String.format("%05d", vo.getUserId())));
        return result;
    }

    private void validateAdminUserFilters(Integer status, Integer roleCode) {
        if (status != null && status != 0 && status != 1 && status != 2) {
            throw new BusinessException(400, "无效的状态筛选：" + status);
        }
        if (roleCode != null && !Set.of(100, 200, 300).contains(roleCode)) {
            throw new BusinessException(400, "无效的角色筛选：" + roleCode);
        }
    }

    private String buildUserCodeKeyword(String keyword) {
        if (keyword == null) return null;
        String upper = keyword.toUpperCase();
        if ("U".equals(upper)) {
            return "U%";
        }
        if (!upper.matches("^U\\d+$")) {
            return null;
        }
        String digits = upper.substring(1);
        if (digits.length() >= 5) {
            return upper;
        }
        if (digits.startsWith("0")) {
            return upper + "%";
        }
        return "U" + String.format("%05d", Long.parseLong(digits)) + "%";
    }

    /** 从搜索词中提取数字 ID，支持纯数字（如"12"）和 U 前缀格式（如"U00012"） */
    private Long parseSearchId(String keyword) {
        if (keyword == null || keyword.isBlank()) return null;
        String s = keyword.trim().replaceFirst("(?i)^U0*", "");
        if (s.matches("\\d+")) {
            try { return Long.parseLong(s); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    /**
     * （管理员）修改用户角色：先清空旧角色再插入新角色
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserRole(Long userId, Integer roleCode) {
        // 1. 查找新角色
        Role newRole = roleService.getByCode(roleCode.longValue());
        if (newRole == null) {
            throw new BusinessException(400, "角色不存在: " + roleCode);
        }
        // 2. 删除用户所有现有角色
        List<Role> existingRoles = roleService.getRolesByUserId(userId);
        for (Role r : existingRoles) {
            getBaseMapper().deleteUserRoleRelation(userId, r.getId());
        }
        // 3. 插入新角色
        getBaseMapper().insertUserRoleRelations(userId, List.of(newRole.getId()));
        if (Integer.valueOf(400).equals(roleCode)) {
            syncCustomerServiceAgent(userId);
        }
        log.info("管理员更新用户角色 userId={}, newRoleCode={}", userId, roleCode);
    }

    /**
     * （管理员）用户统计：平台总数 + 今日新增 + 昨日新增
     */
    @Override
    public Map<String, Long> getUserStats() {
        long total = lambdaQuery().isNull(User::getDeletedAt).count();
        LocalDateTime todayStart     = LocalDate.now().atStartOfDay();
        LocalDateTime yesterdayStart = todayStart.minusDays(1);
        long todayNew = lambdaQuery()
                .ge(User::getCreatedAt, todayStart)
                .isNull(User::getDeletedAt)
                .count();
        long yesterdayNew = lambdaQuery()
                .ge(User::getCreatedAt, yesterdayStart)
                .lt(User::getCreatedAt, todayStart)
                .isNull(User::getDeletedAt)
                .count();
        return Map.of("total", total, "todayNew", todayNew, "yesterdayNew", yesterdayNew);
    }

    /**
     * （管理员）修改用户状态
     */
    @Override
    public void updateUserStatus(Long userId, Integer status) {
        boolean updated = lambdaUpdate()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt)
                .set(User::getStatus, status)
                .update();
        if (!updated) {
            throw new BusinessException(404, "用户不存在或已删除");
        }
        log.info("管理员更新用户状态 userId={}, newStatus={}", userId, status);
    }

    private void syncCustomerServiceAgent(Long userId) {
        User user = lambdaQuery()
                .eq(User::getId, userId)
                .isNull(User::getDeletedAt)
                .one();
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        CustomerServiceAgentUpsertDTO dto = new CustomerServiceAgentUpsertDTO()
                .setUserId(user.getId())
                .setUsername(user.getUsername())
                .setNickname(user.getNickname());

        Result<Void> result = productFeignClient.upsertCustomerServiceAgent(dto);
        if (result == null || !result.isSuccess()) {
            String message = result == null
                    ? "商品服务无响应"
                    : result.getMessage();
            throw new BusinessException(500, "客服资料同步失败：" + message);
        }
        log.info("已同步客服资料 userId={}, username={}", user.getId(), user.getUsername());
    }
}
