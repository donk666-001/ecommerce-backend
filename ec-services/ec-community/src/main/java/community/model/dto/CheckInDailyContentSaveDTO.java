package community.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckInDailyContentSaveDTO {
    @NotNull(message = "userId 不能为空")
    private Long userId;

    private Long id;

    @NotBlank(message = "targetTitle 不能为空")
    private String targetTitle;

    @NotBlank(message = "content 不能为空")
    private String content;

    @NotNull(message = "status 不能为空")
    private Integer status;

    private Integer sortOrder;
}
