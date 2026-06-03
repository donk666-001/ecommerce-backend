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
import cn.ppsnav.expert.service.ExpertService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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

    private final ConsultFeignClient consultFeignClient;
    private final UserFeignClient userFeignClient;

    @Override
    public List<ExpertCardDTO> getRecommendExperts(int limit) {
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
        if (expert == null) return null;
        return new ExpertBasicDTO()
                .setId(expert.getId())
                .setUserId(expert.getUserId())
                .setRealName(expert.getRealName())
                .setAvatar(resolveAvatar(expert))
                .setRoleType(expert.getRoleType().name())
                .setStatus(expert.getStatus().name());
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
