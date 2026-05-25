package cn.ppsnav.expert.service;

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
}
