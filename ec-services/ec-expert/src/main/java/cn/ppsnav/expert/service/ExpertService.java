package cn.ppsnav.expert.service;

import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.expert.dto.ExpertCardDTO;
import cn.ppsnav.expert.model.entity.Expert;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 专家主表 Service 接口
 */
public interface ExpertService extends IService<Expert> {

    /**
     * 查询已审核专家列表，按评分/咨询量降序，用于推荐接口
     *
     * @param limit 返回数量，最大 20
     */
    List<ExpertCardDTO> getRecommendExperts(int limit);

    /**
     * 按 ID 查询专家基础信息（供 ec-consult Feign 调用）
     */
    ExpertBasicDTO getExpertById(Long id);

    /**
     * 根据 userId 查询专家信息（供 ec-consult 校验请求者是否为专家）
     *
     * @param userId 用户 ID（网关透传的 X-User-Id）
     * @return 专家基础信息，无专家记录时返回 null
     */
    ExpertBasicDTO getExpertByUserId(Long userId);

    /**
     * 确保系统预设专家账号在 expert 主表中有对应资料。
     */
    void ensurePredefinedExpertAccount();

    /**
     * 根据 userId 查询当前专家账号可处理的 expertId 集合。
     *
     * @param userId 用户 ID（网关透传的 X-User-Id）
     * @return 可处理的专家主表 ID 列表
     */
    List<Long> getExpertIdsByUserId(Long userId);
}
