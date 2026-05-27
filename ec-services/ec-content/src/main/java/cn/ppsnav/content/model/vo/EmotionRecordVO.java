package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.EmotionRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "情绪记录返回")
public class EmotionRecordVO {
    @Schema(description = "记录ID", example = "1")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-27")
    private LocalDate recordDate;
    @Schema(description = "情绪分值", example = "4")
    private Integer emotionScore;
    @Schema(description = "情绪文字", example = "愉悦")
    private String emotionText;
    @Schema(description = "备注")
    private String note;

    public static EmotionRecordVO from(EmotionRecord e) {
        return EmotionRecordVO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .recordDate(e.getRecordDate())
                .emotionScore(e.getEmotionScore())
                .emotionText(toText(e.getEmotionScore()))
                .note(e.getNote())
                .build();
    }

    public static String toText(Integer score) {
        if (score == null) {
            return null;
        }
        return switch (score) {
            case 1 -> "很差";
            case 2 -> "低落";
            case 3 -> "平静";
            case 4 -> "愉悦";
            case 5 -> "极佳";
            default -> throw new IllegalArgumentException("emotionScore 必须在 1~5 之间");
        };
    }
}
