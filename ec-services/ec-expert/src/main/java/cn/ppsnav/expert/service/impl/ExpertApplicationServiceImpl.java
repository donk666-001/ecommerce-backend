package cn.ppsnav.expert.service.impl;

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

import java.time.LocalDateTime;
import java.util.List;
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

    private final MinioService minioService;
    private final ExpertMapper expertMapper;
    private final UserFeignClient userFeignClient;

    // ──────────────────────── 用户端 ────────────────────────

    @Override
    public String uploadAttachment(MultipartFile file, Long userId) {
        return minioService.upload(file, userId);
    }

    @Override
    public MyApplicationVO submitApplication(Long userId, SubmitApplicationRequest req) {
        ExpertApplication existing = lambdaQuery()
                .eq(ExpertApplication::getUserId, userId)
                .in(ExpertApplication::getStatus, ApplicationStatus.SUBMITTED, ApplicationStatus.REVIEWING)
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

    // ──────────────────────── 管理员端 ────────────────────────

    @Override
    public Page<AdminApplicationVO> listApplicationsForAdmin(String statusFilter, int page, int size) {
        Page<ExpertApplication> pageReq = new Page<>(page, size);
        LambdaQueryWrapper<ExpertApplication> wrapper = new LambdaQueryWrapper<>();
        if (statusFilter != null && !statusFilter.isBlank()) {
            wrapper.eq(ExpertApplication::getStatus, ApplicationStatus.valueOf(statusFilter));
        } else {
            wrapper.in(ExpertApplication::getStatus,
                    ApplicationStatus.SUBMITTED, ApplicationStatus.REVIEWING);
        }
        wrapper.orderByDesc(ExpertApplication::getCreatedAt);
        Page<ExpertApplication> result = page(pageReq, wrapper);

        Page<AdminApplicationVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream()
                .map(app -> toAdminVO(app, null))
                .toList());
        return voPage;
    }

    @Override
    public AdminApplicationVO getApplicationForAdmin(Long appId) {
        ExpertApplication app = getById(appId);
        if (app == null) throw new BusinessException(404, "申请不存在");
        String phone = null;
        try {
            Result<UserInfoDTO> r = userFeignClient.getUserById(app.getUserId());
            if (r != null && r.isSuccess() && r.getData() != null) {
                phone = r.getData().getPhone();
            }
        } catch (Exception e) {
            log.warn("[ExpertApp] 查询手机号失败 userId={}: {}", app.getUserId(), e.getMessage());
        }
        return toAdminVO(app, phone);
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

            Expert existing = expertMapper.selectOne(
                    new LambdaQueryWrapper<Expert>().eq(Expert::getUserId, app.getUserId()));
            if (existing == null) {
                Expert expert = new Expert();
                expert.setUserId(app.getUserId());
                expert.setRoleType(app.getRoleType());
                expert.setRealName(app.getBasicInfo().getRealName());
                expert.setBio(app.getBasicInfo().getBio());
                expert.setStatus(ExpertStatus.APPROVED);
                expert.setApprovedAt(LocalDateTime.now());
                expertMapper.insert(expert);
            } else {
                expertMapper.update(null,
                        new LambdaUpdateWrapper<Expert>()
                                .eq(Expert::getUserId, app.getUserId())
                                .set(Expert::getStatus, ExpertStatus.APPROVED)
                                .set(Expert::getApprovedAt, LocalDateTime.now()));
            }

            try {
                userFeignClient.updatePrivileges(app.getUserId(),
                        new UpdatePrivilegesDTO().setRemove(List.of(300)).setAdd(List.of(200)));
            } catch (Exception e) {
                log.error("[ExpertApp] 更新用户权限失败 userId={}: {}", app.getUserId(), e.getMessage(), e);
                throw new BusinessException(500, "审核通过但权限升级失败，请联系管理员重试");
            }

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

    // ──────────────────────── 私有辅助方法 ────────────────────────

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
        return vo;
    }

    private AdminApplicationVO toAdminVO(ExpertApplication app, String phone) {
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
        vo.setAttachments(app.getAttachments());
        vo.setRejectReason(app.getRejectReason());
        vo.setRejectSuggestion(app.getRejectSuggestion());
        vo.setCreatedAt(app.getCreatedAt());
        vo.setReviewedAt(app.getReviewedAt());
        return vo;
    }
}
