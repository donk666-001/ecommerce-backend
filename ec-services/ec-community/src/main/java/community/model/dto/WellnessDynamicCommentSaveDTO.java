package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "养生动态评论发布请求")
public class WellnessDynamicCommentSaveDTO {
    @Schema(description = "动态ID", example = "1")
    private Long dynamicId;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "父评论ID，可选", example = "2")
    private Long parentId;

    @Schema(description = "评论内容")
    private String content;
}
