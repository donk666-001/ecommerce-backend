package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "养生笔记评论分页查询请求")
public class WellnessNoteCommentPageQueryDTO {

    @Schema(description = "笔记ID", example = "1")
    private Long noteId;

    @Schema(description = "页码，从1开始", example = "1")
    private Long page = 1L;

    @Schema(description = "每页大小", example = "10")
    private Long size = 10L;
}
