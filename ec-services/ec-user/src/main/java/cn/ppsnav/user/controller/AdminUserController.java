package cn.ppsnav.user.controller;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.user.model.vo.UserAdminVO;
import cn.ppsnav.user.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users/admin")
@Tag(name = "管理员-用户管理", description = "管理员查看/修改用户角色和状态")
public class AdminUserController {

    private final UserService userService;

    @GetMapping("/stats")
    @Operation(summary = "用户统计（总数 + 今日新增）")
    public Result<Map<String, Long>> userStats(
            @RequestHeader("X-User-Privileges") String privileges) {
        checkAdmin(privileges);
        return Result.success(userService.getUserStats());
    }

    @GetMapping("/list")
    @Operation(summary = "分页搜索用户列表")
    public Result<Page<UserAdminVO>> listUsers(
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "搜索关键字（用户名/昵称/邮箱/用户ID）")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "账号状态：0=禁用，1=启用，2=锁定")
            @RequestParam(required = false) Integer status,
            @Parameter(description = "角色码：100=管理员，200=专家，300=普通用户")
            @RequestParam(required = false) Integer roleCode,
            @Parameter(description = "排序：desc/asc")
            @RequestParam(required = false) String orderBy,
            @Parameter(description = "注册日期 yyyy-MM-dd")
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        checkAdmin(privileges);
        return Result.success(userService.listUsersAdmin(keyword, page, size, status, roleCode, orderBy, date));
    }

    @PutMapping("/{userId}/role")
    @Operation(summary = "修改用户角色")
    public Result<Void> updateRole(
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "用户 ID") @PathVariable Long userId,
            @RequestBody Map<String, Integer> body) {
        checkAdmin(privileges);
        Integer roleCode = body.get("roleCode");
        if (roleCode == null) {
            return Result.failed(400, "roleCode 不能为空");
        }
        userService.updateUserRole(userId, roleCode);
        return Result.success();
    }

    @PutMapping("/{userId}/status")
    @Operation(summary = "启用/禁用用户")
    public Result<Void> updateStatus(
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "用户 ID") @PathVariable Long userId,
            @RequestBody Map<String, Integer> body) {
        checkAdmin(privileges);
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            return Result.failed(400, "status 必须为 0、1 或 2");
        }
        userService.updateUserStatus(userId, status);
        return Result.success();
    }

    private void checkAdmin(String privileges) {
        boolean isAdmin = privileges != null
                && Arrays.stream(privileges.split(","))
                        .map(String::trim)
                        .anyMatch("100"::equals);
        if (!isAdmin) {
            throw new BusinessException(403, "无管理员权限");
        }
    }
}
