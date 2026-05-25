package cn.ppsnav.circle.service.impl;

import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.circle.model.vo.ExpertCardVO;
import cn.ppsnav.circle.service.CircleService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 圈内首页 Service 实现（通过 Feign 调 ec-expert，无本地数据库）
 */
@Service
@RequiredArgsConstructor
public class CircleServiceImpl implements CircleService {

    private final ExpertFeignClient expertFeignClient;

    /** MinIO public bucket base URL，末尾不含斜杠 */
    @Value("${minio.base-url}")
    private String minioBaseUrl;

    @Override
    public List<ExpertCardVO> getRecommendExperts(int limit) {
        var result = expertFeignClient.getRecommendExperts(limit);
        if (result == null || result.getData() == null) {
            return Collections.emptyList();
        }
        return result.getData().stream()
                .map(this::toVO)
                .toList();
    }

    /** ExpertCardDTO → ExpertCardVO（拼 MinIO URL + 映射职称中文） */
    private ExpertCardVO toVO(ExpertCardDTO dto) {
        return new ExpertCardVO()
                .setId(dto.getId())
                .setName(dto.getRealName())
                .setAvatar(buildAvatarUrl(dto.getAvatar()))
                .setRoleLabel(toRoleLabel(dto.getRoleType()))
                .setBioShort(dto.getBioShort());
    }

    /** objectKey → 完整 MinIO public URL */
    private String buildAvatarUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        return minioBaseUrl + "/" + objectKey;
    }

    /** RoleType 枚举名 → 中文职称 */
    private String toRoleLabel(String roleType) {
        if (roleType == null) return "";
        return switch (roleType.toUpperCase()) {
            case "DOCTOR"       -> "执业医师";
            case "NUTRITIONIST" -> "注册营养师";
            case "REHAB"        -> "康复治疗师";
            case "GURU"         -> "养生达人";
            default             -> roleType;
        };
    }
}
