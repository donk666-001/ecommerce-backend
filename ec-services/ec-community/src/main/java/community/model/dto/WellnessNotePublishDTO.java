package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "养生笔记发布请求")
public class WellnessNotePublishDTO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "标题", example = "小满时节的清淡晚餐分享")
    private String title;

    @Schema(description = "内容", example = "最近晚餐尽量清淡，配合温水和散步，睡眠明显更稳。")
    private String content;

    @Schema(description = "封面URL", example = "https://cdn.xxx.com/cover.jpg")
    private String coverUrl;

    @Schema(description = "类型：1=食疗药膳 2=作息调理 3=运动养生 4=情志疏导 5=节气养生 6=中医妙招", example = "5")
    private Integer noteType;

    @Schema(description = "笔记资源列表")
    private List<WellnessNoteResourceDTO> resources;

    @Data
    public static class WellnessNoteResourceDTO {
        @Schema(description = "资源类型：1=图片 2=视频 3=音频", example = "1")
        private Integer resourceType;

        @Schema(description = "资源URL", example = "https://cdn.xxx.com/a.png")
        private String url;
    }
}
