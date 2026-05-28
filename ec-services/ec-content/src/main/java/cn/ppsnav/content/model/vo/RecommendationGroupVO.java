package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "推荐分组返回")
public class RecommendationGroupVO {
    @Schema(description = "分类编码", example = "diet_therapy")
    private String category;
    @Schema(description = "分类名称", example = "食疗方案")
    private String categoryText;
    @Schema(description = "卡片列表")
    private List<RecommendationCardVO> cards;
}
