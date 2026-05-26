package cn.ppsnav.expert.service.impl;

import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.expert.mapper.ExpertMapper;
import cn.ppsnav.expert.model.entity.Expert;
import cn.ppsnav.expert.model.enums.ExpertStatus;
import cn.ppsnav.expert.service.ExpertService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 专家主表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class ExpertServiceImpl extends ServiceImpl<ExpertMapper, Expert>
        implements ExpertService {

    @Override
    public List<ExpertCardDTO> getRecommendExperts(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 20);

        List<Expert> experts = lambdaQuery()
                .eq(Expert::getStatus, ExpertStatus.APPROVED)
                .orderByDesc(Expert::getApprovedAt)
                .last("LIMIT " + safeLimit)
                .list();

        return experts.stream().map(this::toCardDTO).toList();
    }

    @Override
    public ExpertBasicDTO getExpertById(Long id) {
        Expert expert = getById(id);
        if (expert == null) return null;
        return new ExpertBasicDTO()
                .setId(expert.getId())
                .setUserId(expert.getUserId())
                .setRealName(expert.getRealName())
                .setAvatar(expert.getAvatar())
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
                .setAvatar(expert.getAvatar())
                .setRoleType(expert.getRoleType().name())
                .setStatus(expert.getStatus().name());
    }

    /** Expert 实体 → ExpertCardDTO */
    private ExpertCardDTO toCardDTO(Expert expert) {
        return new ExpertCardDTO()
                .setId(expert.getId())
                .setRealName(expert.getRealName())
                .setAvatar(expert.getAvatar())
                .setRoleType(expert.getRoleType().name())
                .setBio(expert.getBio())
                .setLastActiveAt(expert.getLastActiveAt() != null
                        ? expert.getLastActiveAt().toString() : null);
    }
}
