package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "养生笔记发布返回")
public class WellnessNoteVO {
    @Schema(description = "笔记ID", example = "1")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "内容")
    private String content;
    @Schema(description = "封面URL")
    private String coverUrl;
    @Schema(description = "类型", example = "5")
    private Integer noteType;
    @Schema(description = "类型文字", example = "节气养生")
    private String noteTypeText;
    @Schema(description = "资源列表")
    private List<ResourceVO> resources;
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Data
    @Builder
    public static class ResourceVO {
        private Long id;
        private Integer resourceType;
        private String resourceTypeText;
        private String url;
    }
}
