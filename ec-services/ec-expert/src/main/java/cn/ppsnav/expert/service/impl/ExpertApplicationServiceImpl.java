package cn.ppsnav.expert.service.impl;

import cn.ppsnav.api.notification.client.NotificationFeignClient;
import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UpdatePrivilegesDTO;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.mapper.ExpertApplicationMapper;
import cn.ppsnav.expert.mapper.ExpertMapper;
import cn.ppsnav.expert.model.dto.AdminReviewRequest;
import cn.ppsnav.expert.model.dto.AttachmentDTO;
import cn.ppsnav.expert.model.dto.SubmitApplicationRequest;
import cn.ppsnav.expert.model.entity.Expert;
import cn.ppsnav.expert.model.entity.ExpertApplication;
import cn.ppsnav.expert.model.entity.vo.Attachment;
import cn.ppsnav.expert.model.entity.vo.BasicInfo;
import cn.ppsnav.expert.model.enums.ApplicationStatus;
import cn.ppsnav.expert.model.enums.ExpertStatus;
import cn.ppsnav.expert.model.enums.RoleType;
import cn.ppsnav.expert.model.vo.AdminApplicationVO;
import cn.ppsnav.expert.model.vo.MyApplicationVO;
import cn.ppsnav.expert.service.ExpertApplicationService;
import cn.ppsnav.expert.service.MinioService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 专家认证申请 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpertApplicationServiceImpl extends ServiceImpl<ExpertApplicationMapper, ExpertApplication>
        implements ExpertApplicationService {

    private static final String DEFAULT_AGREEMENT_VERSION = "v1.0";
    private static final String APPROVAL_NOTIFICATION_BODY = "你的专家审核已通过，请前往签约合同";
    private static final String USER_CODE_SQL =
            "CONCAT('U', CASE WHEN CHAR_LENGTH(CAST(user_id AS CHAR)) >= 5 "
                    + "THEN CAST(user_id AS CHAR) ELSE LPAD(user_id, 5, '0') END)";

    private final MinioService minioService;
    private final ExpertMapper expertMapper;
    private final UserFeignClient userFeignClient;
    private final NotificationFeignClient notificationFeignClient;

    // ──────────────────────── 用户端 ────────────────────────

    @Override
    public String uploadAttachment(MultipartFile file, Long userId) {
        return minioService.upload(file, userId);
    }

    @Override
    public MyApplicationVO submitApplication(Long userId, SubmitApplicationRequest req) {
        ExpertApplication existing = lambdaQuery()
                .eq(ExpertApplication::getUserId, userId)
                .in(ExpertApplication::getStatus,
                        ApplicationStatus.SUBMITTED,
                        ApplicationStatus.REVIEWING,
                        ApplicationStatus.APPROVED,
                        ApplicationStatus.SIGNED,
                        ApplicationStatus.ACTIVATED)
                .one();
        if (existing != null) {
            throw new BusinessException(400, "申请已提交，请等待审核结果");
        }

        validateAttachments(req.getRoleType().name(), req.getAttachments());

        BasicInfo basicInfo = new BasicInfo();
        basicInfo.setRealName(req.getRealName());
        basicInfo.setBio(req.getBio());

        List<Attachment> attachments = req.getAttachments().stream().map(dto -> {
            Attachment a = new Attachment();
            a.setDocType(dto.getDocType());
            a.setUrl(dto.getObjectKey());
            a.setFileName(dto.getFileName());
            a.setSize(dto.getSize());
            return a;
        }).toList();

        ExpertApplication app = new ExpertApplication();
        app.setUserId(userId);
        app.setRoleType(req.getRoleType());
        app.setBasicInfo(basicInfo);
        app.setAttachments(attachments);
        app.setStatus(ApplicationStatus.SUBMITTED);
        save(app);

        return toMyVO(app);
    }

    @Override
    public MyApplicationVO getMyApplication(Long userId) {
        ExpertApplication app = lambdaQuery()
                .eq(ExpertApplication::getUserId, userId)
                .orderByDesc(ExpertApplication::getCreatedAt)
                .last("LIMIT 1")
                .one();
        return app == null ? null : toMyVO(app);
    }

    @Override
    public void withdrawApplication(Long userId, Long appId) {
        ExpertApplication app = getById(appId);
        if (app == null || !app.getUserId().equals(userId)) {
            throw new BusinessException(404, "申请不存在");
        }
        if (app.getStatus() != ApplicationStatus.SUBMITTED
                && app.getStatus() != ApplicationStatus.REVIEWING) {
            throw new BusinessException(400, "当前状态不可撤回");
        }
        lambdaUpdate()
                .eq(ExpertApplication::getId, appId)
                .set(ExpertApplication::getStatus, ApplicationStatus.WITHDRAWN)
                .update();
    }

    @Override
    @Transactional
    public MyApplicationVO signContract(Long userId, Long appId) {
        ExpertApplication app = getById(appId);
        if (app == null || !app.getUserId().equals(userId)) {
            throw new BusinessException(404, "申请不存在");
        }
        if (app.getStatus() != ApplicationStatus.APPROVED) {
            throw new BusinessException(400, "当前状态无法签约");
        }

        LocalDateTime now = LocalDateTime.now();
        upsertApprovedExpert(app, now);

        app.setStatus(ApplicationStatus.ACTIVATED);
        app.setAgreementVersion(DEFAULT_AGREEMENT_VERSION);
        app.setSignedAt(now);
        app.setActivatedAt(now);
        lambdaUpdate().eq(ExpertApplication::getId, appId)
                .set(ExpertApplication::getStatus, ApplicationStatus.ACTIVATED)
                .set(ExpertApplication::getAgreementVersion, DEFAULT_AGREEMENT_VERSION)
                .set(ExpertApplication::getSignedAt, now)
                .set(ExpertApplication::getActivatedAt, now)
                .update();
        updateUserToExpert(userId);

        return toMyVO(app);
    }

    // ──────────────────────── 管理员端 ────────────────────────

    @Override
    public Page<AdminApplicationVO> listApplicationsForAdmin(String statusFilter, int page, int size,
                                                             String keyword, String roleType,
                                                             String orderBy, String date) {
        Page<ExpertApplication> pageReq = new Page<>(page, size);
        LambdaQueryWrapper<ExpertApplication> wrapper = new LambdaQueryWrapper<>();
        if (statusFilter != null && !statusFilter.isBlank()) {
            // "APPROVED" 聚合查询所有审核通过后的状态（APPROVED / SIGNED / ACTIVATED）
            if ("APPROVED".equals(statusFilter)) {
                wrapper.in(ExpertApplication::getStatus,
                        ApplicationStatus.APPROVED, ApplicationStatus.SIGNED, ApplicationStatus.ACTIVATED);
            } else {
                wrapper.eq(ExpertApplication::getStatus, ApplicationStatus.valueOf(statusFilter));
            }
        }
        // status 为空时不加任何过滤，返回全部记录
        if (roleType != null && !roleType.isBlank()) {
            try {
                wrapper.eq(ExpertApplication::getRoleType, RoleType.valueOf(roleType));
            } catch (IllegalArgumentException e) {
                throw new BusinessException(400, "无效的角色筛选：" + roleType);
            }
        }

        if (date != null && !date.isBlank()) {
            try {
                LocalDate day = LocalDate.parse(date);
                wrapper.ge(ExpertApplication::getCreatedAt, day.atStartOfDay())
                        .lt(ExpertApplication::getCreatedAt, day.plusDays(1).atStartOfDay());
            } catch (DateTimeParseException e) {
                throw new BusinessException(400, "无效的日期筛选：" + date);
            }
        }

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            String upperKw = kw.toUpperCase();
            wrapper.and(w -> {
                if ("U".equalsIgnoreCase(kw)) {
                    w.apply(USER_CODE_SQL + " LIKE {0}", "U%");
                } else if (upperKw.matches("^U\\d+$")) {
                    String userCodeDigits = upperKw.substring(1);
                    if (userCodeDigits.length() >= 5) {
                        w.apply(USER_CODE_SQL + " = {0}", upperKw);
                    } else if (userCodeDigits.startsWith("0")) {
                        w.apply(USER_CODE_SQL + " LIKE {0}", upperKw + "%");
                    } else {
                        w.apply(USER_CODE_SQL + " LIKE {0}",
                                "U" + String.format("%05d", Long.parseLong(userCodeDigits)) + "%");
                    }
                } else if (kw.matches("^\\d+$")) {
                    w.eq(ExpertApplication::getUserId, Long.parseLong(kw))
                            .or()
                            .apply("JSON_UNQUOTE(JSON_EXTRACT(basic_info, '$.realName')) LIKE {0}", "%" + kw + "%");
                } else {
                    w.apply("JSON_UNQUOTE(JSON_EXTRACT(basic_info, '$.realName')) LIKE {0}", "%" + kw + "%");
                }
            });
        }

        if ("asc".equalsIgnoreCase(orderBy)) {
            wrapper.orderByAsc(ExpertApplication::getCreatedAt);
        } else {
            wrapper.orderByDesc(ExpertApplication::getCreatedAt);
        }
        Page<ExpertApplication> result = page(pageReq, wrapper);

        Page<AdminApplicationVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream()
                .map(app -> toAdminVO(app, null, null))
                .toList());
        return voPage;
    }

    @Override
    public AdminApplicationVO getApplicationForAdmin(Long appId) {
        ExpertApplication app = getById(appId);
        if (app == null) throw new BusinessException(404, "申请不存在");
        String phone = null;
        String email = null;
        try {
            Result<UserInfoDTO> r = userFeignClient.getUserById(app.getUserId());
            if (r != null && r.isSuccess() && r.getData() != null) {
                phone = r.getData().getPhone();
                email = r.getData().getEmail();
            }
        } catch (Exception e) {
            log.warn("[ExpertApp] 查询用户信息失败 userId={}: {}", app.getUserId(), e.getMessage());
        }
        return toAdminVO(app, phone, email);
    }

    @Override
    @Transactional
    public void reviewApplication(Long adminId, Long appId, AdminReviewRequest req) {
        ExpertApplication app = getById(appId);
        if (app == null) throw new BusinessException(404, "申请不存在");
        if (app.getStatus() != ApplicationStatus.SUBMITTED
                && app.getStatus() != ApplicationStatus.REVIEWING) {
            throw new BusinessException(400, "当前状态无法审核");
        }

        if ("APPROVE".equals(req.getAction())) {
            lambdaUpdate().eq(ExpertApplication::getId, appId)
                    .set(ExpertApplication::getStatus, ApplicationStatus.APPROVED)
                    .set(ExpertApplication::getReviewAdminId, adminId)
                    .set(ExpertApplication::getReviewedAt, LocalDateTime.now())
                    .update();

            sendApprovalNotification(app);

        } else if ("REJECT".equals(req.getAction())) {
            if (req.getRejectReason() == null || req.getRejectReason().isBlank()) {
                throw new BusinessException(400, "驳回必须填写原因");
            }
            lambdaUpdate().eq(ExpertApplication::getId, appId)
                    .set(ExpertApplication::getStatus, ApplicationStatus.REJECTED)
                    .set(ExpertApplication::getRejectReason, req.getRejectReason())
                    .set(ExpertApplication::getRejectSuggestion, req.getRejectSuggestion())
                    .set(ExpertApplication::getReviewAdminId, adminId)
                    .set(ExpertApplication::getReviewedAt, LocalDateTime.now())
                    .update();
        } else {
            throw new BusinessException(400, "无效的操作：" + req.getAction());
        }
    }

    /**
     * （管理员）专家统计：已入驻总数 + 今日新增（以 activatedAt 当日为准）
     */
    @Override
    public Map<String, Long> getExpertStats() {
        long total = lambdaQuery()
                .eq(ExpertApplication::getStatus, ApplicationStatus.ACTIVATED)
                .count();
        LocalDateTime todayStart = java.time.LocalDate.now().atStartOfDay();
        long todayNew = lambdaQuery()
                .eq(ExpertApplication::getStatus, ApplicationStatus.ACTIVATED)
                .ge(ExpertApplication::getActivatedAt, todayStart)
                .count();
        return Map.of("total", total, "todayNew", todayNew);
    }

    // ──────────────────────── 私有辅助方法 ────────────────────────

    private void upsertApprovedExpert(ExpertApplication app, LocalDateTime approvedAt) {
        String userAvatar = getUserAvatar(app.getUserId());
        Expert existing = expertMapper.selectOne(
                new LambdaQueryWrapper<Expert>().eq(Expert::getUserId, app.getUserId()));
        if (existing == null) {
            Expert expert = new Expert();
            expert.setUserId(app.getUserId());
            expert.setRoleType(app.getRoleType());
            expert.setRealName(app.getBasicInfo().getRealName());
            expert.setBio(app.getBasicInfo().getBio());
            expert.setAvatar(userAvatar);
            expert.setStatus(ExpertStatus.APPROVED);
            expert.setApprovedAt(approvedAt);
            expertMapper.insert(expert);
            return;
        }

        LambdaUpdateWrapper<Expert> updateWrapper = new LambdaUpdateWrapper<Expert>()
                .eq(Expert::getUserId, app.getUserId())
                .set(Expert::getRoleType, app.getRoleType())
                .set(Expert::getRealName, app.getBasicInfo().getRealName())
                .set(Expert::getBio, app.getBasicInfo().getBio())
                .set(Expert::getStatus, ExpertStatus.APPROVED)
                .set(Expert::getApprovedAt, approvedAt);
        if (userAvatar != null && !userAvatar.isBlank()) {
            updateWrapper.set(Expert::getAvatar, userAvatar);
        }
        expertMapper.update(null, updateWrapper);
    }

    private String getUserAvatar(Long userId) {
        try {
            Result<UserInfoDTO> result = userFeignClient.getUserById(userId);
            if (result != null && result.isSuccess() && result.getData() != null) {
                return result.getData().getAvatar();
            }
        } catch (Exception e) {
            log.warn("[ExpertApp] 查询用户头像失败 userId={}: {}", userId, e.getMessage());
        }
        return null;
    }

    private void updateUserToExpert(Long userId) {
        try {
            Result<Void> privilegeResult = userFeignClient.updatePrivileges(userId,
                    new UpdatePrivilegesDTO().setRemove(List.of(300)).setAdd(List.of(200)));
            if (privilegeResult == null || !privilegeResult.isSuccess()) {
                String message = privilegeResult == null ? "empty response" : privilegeResult.getMessage();
                throw new BusinessException(500, "权限升级失败：" + message);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("[ExpertApp] 更新用户权限失败 userId={}: {}", userId, e.getMessage(), e);
            throw new BusinessException(500, "签约成功但权限开通失败，请联系管理员重试");
        }
    }

    private void sendApprovalNotification(ExpertApplication app) {
        if (notificationFeignClient == null) {
            log.warn("[ExpertApp] notificationFeignClient 未初始化，跳过审核通过通知 appId={}", app.getId());
            return;
        }
        try {
            NotificationCreateDTO dto = new NotificationCreateDTO()
                    .setUserId(app.getUserId())
                    .setType("expert.approved")
                    .setTitle("专家审核已通过")
                    .setBody(APPROVAL_NOTIFICATION_BODY)
                    .setPayload(Map.of(
                            "applicationId", app.getId(),
                            "action", "sign_contract"));
            Result<Map<String, Long>> result = notificationFeignClient.createNotification(dto);
            if (result == null || !result.isSuccess()) {
                String message = result == null ? "empty response" : result.getMessage();
                log.warn("[ExpertApp] 审核通过通知发送失败 userId={}, appId={}, reason={}",
                        app.getUserId(), app.getId(), message);
            }
        } catch (Exception e) {
            log.warn("[ExpertApp] 审核通过通知发送异常 userId={}, appId={}: {}",
                    app.getUserId(), app.getId(), e.getMessage(), e);
        }
    }

    private void validateAttachments(String roleTypeName, List<AttachmentDTO> attachments) {
        Set<String> provided = attachments.stream()
                .map(AttachmentDTO::getDocType)
                .collect(Collectors.toSet());
        for (String required : getRequiredDocTypes(roleTypeName)) {
            if (!provided.contains(required)) {
                throw new BusinessException(400, "缺少必要附件：" + required);
            }
        }
    }

    private List<String> getRequiredDocTypes(String roleTypeName) {
        List<String> base = List.of("id_card_front", "id_card_back");
        return switch (roleTypeName) {
            case "DOCTOR" -> Stream.concat(base.stream(),
                    Stream.of("medical_license", "practice_cert")).toList();
            case "NUTRITIONIST" -> Stream.concat(base.stream(),
                    Stream.of("nutrition_cert")).toList();
            case "REHAB" -> Stream.concat(base.stream(),
                    Stream.of("rehab_cert")).toList();
            default -> base;
        };
    }

    private MyApplicationVO toMyVO(ExpertApplication app) {
        MyApplicationVO vo = new MyApplicationVO();
        vo.setId(app.getId());
        vo.setStatus(app.getStatus().name());
        vo.setRoleType(app.getRoleType().name());
        if (app.getBasicInfo() != null) {
            vo.setRealName(app.getBasicInfo().getRealName());
            vo.setBio(app.getBasicInfo().getBio());
        }
        vo.setAttachments(app.getAttachments());
        vo.setRejectReason(app.getRejectReason());
        vo.setRejectSuggestion(app.getRejectSuggestion());
        vo.setCreatedAt(app.getCreatedAt());
        vo.setReviewedAt(app.getReviewedAt());
        vo.setAgreementVersion(app.getAgreementVersion());
        vo.setSignedAt(app.getSignedAt());
        vo.setActivatedAt(app.getActivatedAt());
        return vo;
    }

    private AdminApplicationVO toAdminVO(ExpertApplication app, String phone, String email) {
        AdminApplicationVO vo = new AdminApplicationVO();
        vo.setId(app.getId());
        vo.setStatus(app.getStatus().name());
        vo.setRoleType(app.getRoleType().name());
        vo.setUserId(app.getUserId());
        if (app.getBasicInfo() != null) {
            vo.setRealName(app.getBasicInfo().getRealName());
            vo.setBio(app.getBasicInfo().getBio());
        }
        vo.setPhone(phone);
        vo.setEmail(email);
        vo.setAttachments(app.getAttachments());
        vo.setRejectReason(app.getRejectReason());
        vo.setRejectSuggestion(app.getRejectSuggestion());
        vo.setCreatedAt(app.getCreatedAt());
        vo.setReviewedAt(app.getReviewedAt());
        vo.setAgreementVersion(app.getAgreementVersion());
        vo.setSignedAt(app.getSignedAt());
        vo.setActivatedAt(app.getActivatedAt());
        return vo;
    }
}
