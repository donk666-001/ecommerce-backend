package cn.ppsnav.expert.service.impl;

import cn.ppsnav.api.consult.client.ConsultFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.expert.mapper.ExpertMapper;
import cn.ppsnav.expert.model.entity.Expert;
import cn.ppsnav.expert.model.enums.ExpertStatus;
import cn.ppsnav.expert.model.enums.RoleType;
import cn.ppsnav.expert.service.ExpertService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 专家主表 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpertServiceImpl extends ServiceImpl<ExpertMapper, Expert>
        implements ExpertService {

    private static final String PREDEFINED_EXPERT_USERNAME = "expert";
    private static final String PREDEFINED_EXPERT_REAL_NAME = "\u5f20\u533b\u751f";

    private final ConsultFeignClient consultFeignClient;
    private final UserFeignClient userFeignClient;

    @Override
    public List<ExpertCardDTO> getRecommendExperts(int limit) {
        ensurePredefinedExpertAccount();
        int safeLimit = Math.min(Math.max(limit, 1), 20);

        List<Expert> experts = lambdaQuery()
                .eq(Expert::getStatus, ExpertStatus.APPROVED)
                .orderByDesc(Expert::getApprovedAt)
                .last("LIMIT " + safeLimit)
                .list();

        // 查询在线专家 ID（降级：Feign 失败时全部视为离线）
        Set<Long> onlineIds;
        try {
            onlineIds = consultFeignClient.getOnlineExpertIds();
            if (onlineIds == null) onlineIds = Set.of();
        } catch (Exception e) {
            log.warn("[ExpertService] 查询在线专家 ID 失败，降级为全部离线: {}", e.getMessage());
            onlineIds = Set.of();
        }

        final Set<Long> finalOnlineIds = onlineIds;
        return experts.stream().map(e -> toCardDTO(e, finalOnlineIds)).toList();
    }

    @Override
    public ExpertBasicDTO getExpertById(Long id) {
        Expert expert = getById(id);
        if (expert == null) return null;
        return new ExpertBasicDTO()
                .setId(expert.getId())
                .setUserId(expert.getUserId())
                .setRealName(expert.getRealName())
                .setAvatar(resolveAvatar(expert))
                .setRoleType(expert.getRoleType().name())
                .setStatus(expert.getStatus().name());
    }

    @Override
    public ExpertBasicDTO getExpertByUserId(Long userId) {
        Expert expert = lambdaQuery().eq(Expert::getUserId, userId).one();
        if (expert == null) {
            expert = createPredefinedExpertIfNeeded(userId);
        }
        if (expert == null) return null;
        return new ExpertBasicDTO()
                .setId(expert.getId())
                .setUserId(expert.getUserId())
                .setRealName(expert.getRealName())
                .setAvatar(resolveAvatar(expert))
                .setRoleType(expert.getRoleType().name())
                .setStatus(expert.getStatus().name());
    }

    @Override
    public List<Long> getExpertIdsByUserId(Long userId) {
        Expert expert = lambdaQuery().eq(Expert::getUserId, userId).one();
        if (expert == null) {
            expert = createPredefinedExpertIfNeeded(userId);
        }
        if (expert == null || expert.getId() == null) {
            return List.of();
        }

        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        ids.add(expert.getId());

        if (isPredefinedExpertUser(userId)) {
            lambdaQuery()
                    .eq(Expert::getRealName, PREDEFINED_EXPERT_REAL_NAME)
                    .list()
                    .stream()
                    .map(Expert::getId)
                    .filter(id -> id != null)
                    .forEach(ids::add);
        }
        return List.copyOf(ids);
    }

    private Expert createPredefinedExpertIfNeeded(Long userId) {
        try {
            Result<UserInfoDTO> result = userFeignClient.getUserById(userId);
            UserInfoDTO user = result != null && result.isSuccess() ? result.getData() : null;
            if (user == null || !PREDEFINED_EXPERT_USERNAME.equalsIgnoreCase(user.getUsername())) {
                return null;
            }

            return ensurePredefinedExpert(user);
        } catch (Exception e) {
            log.warn("[ExpertService] 自动补齐预置专家记录失败 userId={}: {}", userId, e.getMessage());
            return null;
        }
    }

    @Override
    public void ensurePredefinedExpertAccount() {
        try {
            Result<UserInfoDTO> result = userFeignClient.getUserByUsername(PREDEFINED_EXPERT_USERNAME);
            UserInfoDTO user = result != null && result.isSuccess() ? result.getData() : null;
            if (user == null || user.getId() == null) {
                return;
            }
            ensurePredefinedExpert(user);
        } catch (Exception e) {
            log.warn("[ExpertService] 预置专家账号检查失败: {}", e.getMessage());
        }
    }

    private Expert ensurePredefinedExpert(UserInfoDTO user) {
        Expert existing = lambdaQuery().eq(Expert::getUserId, user.getId()).one();
        if (existing != null) {
            normalizePredefinedExpert(existing);
            updateById(existing);
            return existing;
        }

        Expert demoExpert = lambdaQuery()
                .eq(Expert::getRealName, PREDEFINED_EXPERT_REAL_NAME)
                .orderByAsc(Expert::getId)
                .last("LIMIT 1")
                .one();
        if (demoExpert != null) {
            demoExpert.setUserId(user.getId());
            normalizePredefinedExpert(demoExpert);
            updateById(demoExpert);
            return demoExpert;
        }

        return createApprovedPredefinedExpert(user);
    }

    private Expert createApprovedPredefinedExpert(UserInfoDTO user) {
        LocalDateTime now = LocalDateTime.now();
        Expert expert = new Expert();
        expert.setUserId(user.getId());
        normalizePredefinedExpert(expert);
        expert.setCreatedAt(now);
        try {
            save(expert);
            return expert;
        } catch (DuplicateKeyException e) {
            return lambdaQuery().eq(Expert::getUserId, user.getId()).one();
        }
    }

    private void normalizePredefinedExpert(Expert expert) {
        LocalDateTime now = LocalDateTime.now();
        expert.setRoleType(RoleType.DOCTOR);
        expert.setRealName(PREDEFINED_EXPERT_REAL_NAME);
        expert.setBio("擅长心血管疾病诊疗，从医20年，专注中西医结合治疗。");
        expert.setStatus(ExpertStatus.APPROVED);
        expert.setApprovedAt(now);
        expert.setLastActiveAt(now);
        expert.setUpdatedAt(now);
    }

    private boolean isPredefinedExpertUser(Long userId) {
        try {
            Result<UserInfoDTO> result = userFeignClient.getUserById(userId);
            UserInfoDTO user = result != null && result.isSuccess() ? result.getData() : null;
            return user != null && PREDEFINED_EXPERT_USERNAME.equalsIgnoreCase(user.getUsername());
        } catch (Exception e) {
            log.warn("[ExpertService] 查询预置专家账号身份失败 userId={}: {}", userId, e.getMessage());
            return false;
        }
    }

    /** Expert 实体 → ExpertCardDTO（含在线状态） */
    private ExpertCardDTO toCardDTO(Expert expert, Set<Long> onlineIds) {
        return new ExpertCardDTO()
                .setId(expert.getId())
                .setRealName(expert.getRealName())
                .setAvatar(resolveAvatar(expert))
                .setRoleType(expert.getRoleType().name())
                .setBio(expert.getBio())
                .setLastActiveAt(expert.getLastActiveAt() != null
                        ? expert.getLastActiveAt().toString() : null)
                .setIsOnline(onlineIds.contains(expert.getId()));
    }

    private String resolveAvatar(Expert expert) {
        if (expert.getAvatar() != null && !expert.getAvatar().isBlank()) {
            return expert.getAvatar();
        }
        try {
            Result<UserInfoDTO> result = userFeignClient.getUserById(expert.getUserId());
            if (result != null && result.isSuccess() && result.getData() != null) {
                String avatar = result.getData().getAvatar();
                if (avatar != null && !avatar.isBlank()) {
                    lambdaUpdate()
                            .eq(Expert::getId, expert.getId())
                            .set(Expert::getAvatar, avatar)
                            .update();
                    expert.setAvatar(avatar);
                    return avatar;
                }
            }
        } catch (Exception e) {
            log.warn("[ExpertService] 查询专家头像失败 expertId={}, userId={}: {}",
                    expert.getId(), expert.getUserId(), e.getMessage());
        }
        return null;
    }

}
