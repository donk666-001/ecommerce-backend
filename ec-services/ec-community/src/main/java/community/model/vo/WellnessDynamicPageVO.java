package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "养生动态分页返回")
public class WellnessDynamicPageVO {
    private Long page;
    private Long size;
    private Long total;
    private Long pages;
    private List<ItemVO> records;

    @Data
    @Builder
    public static class ItemVO {
        private Long id;
        private Long userId;
        private String content;
        private String coverUrl;
        private Integer dynamicType;
        private String dynamicTypeText;
        private Integer resourceCount;
        private String firstResourceUrl;
        private LocalDateTime createdAt;
    }
}
