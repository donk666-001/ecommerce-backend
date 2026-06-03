package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "养生笔记评论分页返回")
public class WellnessNoteCommentPageVO {
    private Long page;
    private Long size;
    private Long total;
    private Long pages;
    private List<ItemVO> records;

    @Data
    @Builder
    public static class ItemVO {
        private Long id;
        private Long noteId;
        private Long userId;
        private Long parentId;
        private String content;
        private Integer status;
        private LocalDateTime createdAt;
    }
}
