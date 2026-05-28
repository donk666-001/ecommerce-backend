package cn.ppsnav.content.service;

import cn.ppsnav.content.model.vo.RecommendationCardVO;
import cn.ppsnav.content.model.vo.RecommendationHomeVO;

import java.util.List;

public interface RecommendationService {
    RecommendationHomeVO getHomeRecommendations(Long userId);

    List<RecommendationCardVO> listRecommendationsByCategory(String category, Long userId);
}
