package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "养生动态发布请求")
public class WellnessDynamicPublishDTO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "动态内容")
    private String content;

    @Schema(description = "封面URL")
    private String coverUrl;

    @Schema(description = "动态类型，1=图文 2=视频 3=纯文字 4=音频", example = "1")
    private Integer dynamicType;

    @Schema(description = "资源列表")
    private List<WellnessDynamicResourceDTO> resources;

    @Data
    public static class WellnessDynamicResourceDTO {
        @Schema(description = "资源类型，1=图片 2=视频 3=音频", example = "1")
        private Integer resourceType;

        @Schema(description = "资源URL")
        private String url;
    }
}
