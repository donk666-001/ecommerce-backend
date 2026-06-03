package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "养生动态分页查询请求")
public class WellnessDynamicPageQueryDTO {
    @Schema(description = "页码，从1开始", example = "1")
    private Long page = 1L;

    @Schema(description = "每页大小", example = "10")
    private Long size = 10L;

    @Schema(description = "动态类型，1=图文 2=视频 3=纯文字 4=音频", example = "1")
    private Integer dynamicType;
}
