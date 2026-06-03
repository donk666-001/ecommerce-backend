package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "养生笔记分页返回")
public class WellnessNotePageVO {
    @Schema(description = "当前页", example = "1")
    private Long page;
    @Schema(description = "每页大小", example = "10")
    private Long size;
    @Schema(description = "总条数", example = "100")
    private Long total;
    @Schema(description = "总页数", example = "10")
    private Long pages;
    @Schema(description = "笔记列表")
    private List<ItemVO> records;

    @Data
    @Builder
    public static class ItemVO {
        private Long id;
        private Long userId;
        private String title;
        private String coverUrl;
        private Integer noteType;
        private String noteTypeText;
        private String summary;
        private Integer resourceCount;
        private String firstResourceUrl;
        private LocalDateTime createdAt;
    }
}
