package community.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "其他人养生笔记分页查询请求")
public class WellnessNoteOtherPageQueryDTO {

    @Schema(description = "当前用户ID，用于排除自己", example = "1")
    private Long userId;

    @Schema(description = "页码，从1开始", example = "1")
    private Long page = 1L;

    @Schema(description = "每页大小", example = "10")
    private Long size = 10L;

    @Schema(description = "笔记类型，1=食疗药膳 2=作息调理 3=运动养生 4=情志疏导 5=节气养生 6=中医妙招", example = "5")
    private Integer noteType;
}
