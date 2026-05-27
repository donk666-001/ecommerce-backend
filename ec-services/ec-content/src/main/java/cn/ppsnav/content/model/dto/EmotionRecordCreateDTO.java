package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "新增情绪记录请求")
public class EmotionRecordCreateDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-27")
    private LocalDate recordDate;
    @Schema(description = "情绪分值，1=很差 2=低落 3=平静 4=愉悦 5=极佳", example = "4")
    private Integer emotionScore;
    @Schema(description = "备注", example = "今天状态不错")
    private String note;
}
