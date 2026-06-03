package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "养生动态发布返回")
public class WellnessDynamicVO {
    private Long id;
    private Long userId;
    private String content;
    private String coverUrl;
    private Integer dynamicType;
    private String dynamicTypeText;
    private List<ResourceVO> resources;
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
