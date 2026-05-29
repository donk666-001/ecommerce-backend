package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "首页今日精选返回")
public class RecommendationHomeVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "标题", example = "今日为你精选")
    private String title;
    @Schema(description = "一句话摘要", example = "根据你的体质、经期、睡眠和节气动态推荐")
    private String summary;
    @Schema(description = "按分类分组的推荐卡片")
    private List<RecommendationGroupVO> groups;
}
