package cn.ppsnav.expert.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.model.dto.AdminReviewRequest;
import cn.ppsnav.expert.model.dto.SubmitApplicationRequest;
import cn.ppsnav.expert.model.vo.AdminApplicationVO;
import cn.ppsnav.expert.model.vo.MyApplicationVO;
import cn.ppsnav.expert.service.ExpertApplicationService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 专家认证申请接口（用户端 + 管理员端）
 * 管理员接口通过读取 X-User-Privileges 请求头校验权限（含 "100" = ADMIN）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/experts/apply")
@Tag(name = "名医健康圈-专家认证申请", description = "普通用户提交认证申请；管理员审核")
public class ExpertApplicationController {

    private final ExpertApplicationService applicationService;

    // ──────────────────────── 用户端 ────────────────────────

    @PostMapping("/attachment")
    @Operation(summary = "上传认证附件", description = "multipart/form-data，返回 MinIO objectKey")
    public Result<String> uploadAttachment(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("file") MultipartFile file) {
        String objectKey = applicationService.uploadAttachment(file, userId);
        return Result.success(objectKey);
    }

    @PostMapping
    @Operation(summary = "提交认证申请", description = "提交角色选择 + 基本信息 + 附件列表")
    public Result<MyApplicationVO> submitApplication(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SubmitApplicationRequest req) {
        return Result.success(applicationService.submitApplication(userId, req));
    }

    @GetMapping("/my")
    @Operation(summary = "查询我的申请状态", description = "返回最新一条申请，无申请返回 null data")
    public Result<MyApplicationVO> getMyApplication(
            @RequestHeader("X-User-Id") Long userId) {
        return Result.success(applicationService.getMyApplication(userId));
    }

    @PostMapping("/{appId}/withdraw")
    @Operation(summary = "撤回申请", description = "仅 SUBMITTED/REVIEWING 状态可撤回")
    public Result<Void> withdrawApplication(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "申请 ID") @PathVariable Long appId) {
        applicationService.withdrawApplication(userId, appId);
        return Result.success();
    }

    @PostMapping("/{appId}/sign")
    @Operation(summary = "签署专家入驻合同", description = "审核通过后用户确认签约，签约成功即开通专家权限")
    public Result<MyApplicationVO> signContract(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(description = "申请 ID") @PathVariable Long appId) {
        return Result.success(applicationService.signContract(userId, appId));
    }

    // ──────────────────────── 管理员端 ────────────────────────

    @GetMapping("/admin/stats")
    @Operation(summary = "（管理员）专家统计（已入驻总数 + 今日新增）")
    public Result<java.util.Map<String, Long>> adminStats(
            @RequestHeader("X-User-Privileges") String privileges) {
        checkAdmin(privileges);
        return Result.success(applicationService.getExpertStats());
    }

    @GetMapping("/admin/list")
    @Operation(summary = "（管理员）申请列表", description = "status 参数可选，默认返回 SUBMITTED+REVIEWING")
    public Result<Page<AdminApplicationVO>> adminListApplications(
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "状态筛选") @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "关键词：姓名或用户 ID") @RequestParam(required = false) String keyword,
            @Parameter(description = "角色筛选") @RequestParam(required = false) String roleType,
            @Parameter(description = "排序：desc/asc") @RequestParam(required = false) String orderBy,
            @Parameter(description = "提交日期 yyyy-MM-dd") @RequestParam(required = false) String date) {
        checkAdmin(privileges);
        return Result.success(applicationService.listApplicationsForAdmin(
                status, page, size, keyword, roleType, orderBy, date));
    }

    @GetMapping("/admin/{appId}")
    @Operation(summary = "（管理员）申请详情", description = "含手机号（Feign 查 ec-user）")
    public Result<AdminApplicationVO> adminGetApplication(
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "申请 ID") @PathVariable Long appId) {
        checkAdmin(privileges);
        return Result.success(applicationService.getApplicationForAdmin(appId));
    }

    @PostMapping("/admin/{appId}/review")
    @Operation(summary = "（管理员）审核申请", description = "action: APPROVE 或 REJECT（需填 rejectReason）")
    public Result<Void> adminReviewApplication(
            @RequestHeader("X-User-Id") Long adminId,
            @RequestHeader("X-User-Privileges") String privileges,
            @Parameter(description = "申请 ID") @PathVariable Long appId,
            @Valid @RequestBody AdminReviewRequest req) {
        checkAdmin(privileges);
        applicationService.reviewApplication(adminId, appId, req);
        return Result.success();
    }

    /** 校验权限码是否含管理员（100） */
    private void checkAdmin(String privileges) {
        boolean isAdmin = privileges != null
                && java.util.Arrays.stream(privileges.split(","))
                        .map(String::trim)
                        .anyMatch("100"::equals);
        if (!isAdmin) {
            throw new cn.ppsnav.common.core.exception.BusinessException(403, "无管理员权限");
        }
    }
}
