package cn.ppsnav.circle.service;

import cn.ppsnav.circle.model.vo.ExpertCardVO;

import java.util.List;

/**
 * 圈内首页 Service 接口
 */
public interface CircleService {

    /**
     * 获取推荐专家列表，供在线咨询 tab 顶部展示
     *
     * @param limit 返回数量，最大 20
     */
    List<ExpertCardVO> getRecommendExperts(int limit);
}
