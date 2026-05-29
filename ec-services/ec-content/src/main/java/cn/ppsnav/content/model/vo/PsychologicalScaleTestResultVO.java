package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
@Schema(description = "统一量表测试结果返回")
public class PsychologicalScaleTestResultVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "量表编码", example = "SAS")
    private String scaleCode;
    @Schema(description = "量表名称", example = "焦虑自评量表")
    private String scaleName;
    @Schema(description = "原始分", example = "30.0")
    private Double rawScore;
    @Schema(description = "标准分", example = "37.5")
    private Double standardScore;
    @Schema(description = "结果等级", example = "轻度")
    private String resultLevel;
    @Schema(description = "结果描述")
    private String resultDesc;
    @Schema(description = "额外结果JSON")
    private String resultJson;
    @Schema(description = "维度分数/分项结果")
    private Map<String, Double> dimensionScores;
    @Schema(description = "答案明细")
    private List<AnswerVO> answers;

    @Data
    @Builder
    public static class AnswerVO {
        @Schema(description = "题号", example = "Q01")
        private String questionNo;
        @Schema(description = "题目内容")
        private String questionText;
        @Schema(description = "选项编码", example = "A")
        private String optionCode;
        @Schema(description = "选项文字", example = "从不")
        private String optionText;
        @Schema(description = "得分", example = "1")
        private Integer scoreValue;
        @Schema(description = "是否反向计分", example = "0")
        private Integer reverseScored;
    }
}
