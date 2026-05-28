package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "统一推荐卡片")
public class RecommendationCardVO {
    @Schema(description = "内容ID", example = "1001")
    private Long id;
    @Schema(description = "推荐分类", example = "diet_therapy")
    private String category;
    @Schema(description = "推荐分类文字", example = "食疗方案")
    private String categoryText;
    @Schema(description = "内容标题", example = "黄体期温补食疗")
    private String title;
    @Schema(description = "副标题/简述", example = "适合黄体期的温补饮食建议")
    private String subtitle;
    @Schema(description = "封面图地址", example = "https://cdn.xxx.com/cover.jpg")
    private String coverUrl;
    @Schema(description = "推荐理由", example = "根据你最近的经期与体质匹配")
    private String reason;
    @Schema(description = "目标类型", example = "recipe")
    private String targetType;
    @Schema(description = "目标ID", example = "2001")
    private Long targetId;
    @Schema(description = "跳转地址", example = "/recipe/2001")
    private String targetUrl;
    @Schema(description = "标签", example = "[\"黄体期\",\"温补\",\"食疗\"]")
    private List<String> tags;
    @Schema(description = "推荐分数", example = "0.98")
    private Double score;
}
