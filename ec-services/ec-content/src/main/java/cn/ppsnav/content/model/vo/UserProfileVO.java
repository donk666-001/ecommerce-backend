package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "用户画像返回")
public class UserProfileVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "画像标题", example = "阴虚体质 · 立夏 · 黄体期 · 浅睡型")
    private String profileTitle;
    @Schema(description = "画像标签")
    private List<String> profileTags;
    @Schema(description = "摘要信息")
    private SummaryVO summary;
    @Schema(description = "推荐内容")
    private List<RecommendationVO> recommendations;

    @Data
    @Builder
    public static class SummaryVO {
        private String constitution;
        private String solarTerm;
        private String menstrualPhase;
        private String sleepType;
    }

    @Data
    @Builder
    public static class RecommendationVO {
        private String type;
        private String title;
        private String desc;
    }
}
