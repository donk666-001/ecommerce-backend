package community.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CheckInDailyContentVO {
    private Long id;
    private Long userId;
    private String targetTitle;
    private String content;
    private Integer status;
    private String statusText;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
