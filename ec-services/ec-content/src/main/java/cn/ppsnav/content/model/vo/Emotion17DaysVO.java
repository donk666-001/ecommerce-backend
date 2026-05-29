package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "近17日情绪统计返回")
public class Emotion17DaysVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "近17日记录列表")
    private List<DayEmotionVO> days;
    @Schema(description = "平均分", example = "3.42")
    private Double averageScore;
    @Schema(description = "平均分对应情绪文字", example = "平静")
    private String averageText;

    @Data
    @Builder
    public static class DayEmotionVO {
        @Schema(description = "日期", example = "2026-05-27")
        private LocalDate recordDate;
        @Schema(description = "情绪分值", example = "4")
        private Integer emotionScore;
        @Schema(description = "情绪文字", example = "愉悦")
        private String emotionText;
    }
}
