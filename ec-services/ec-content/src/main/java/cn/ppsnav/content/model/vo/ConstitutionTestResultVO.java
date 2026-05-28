package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
@Schema(description = "体质测试结果返回")
public class ConstitutionTestResultVO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "主体质编码", example = "yang_xu")
    private String primaryConstitutionCode;
    @Schema(description = "主体质名称", example = "阳虚质")
    private String primaryConstitutionName;
    @Schema(description = "主体质分数", example = "78.0")
    private Double primaryScore;
    @Schema(description = "兼体质编码", example = "qi_xu")
    private String secondaryConstitutionCode;
    @Schema(description = "兼体质名称", example = "气虚质")
    private String secondaryConstitutionName;
    @Schema(description = "兼体质分数", example = "66.0")
    private Double secondaryScore;
    @Schema(description = "各体质维度分数")
    private Map<String, Double> dimensionScores;
    @Schema(description = "答案详情")
    private List<AnswerResultVO> answers;

    @Data
    @Builder
    public static class AnswerResultVO {
        @Schema(description = "题号", example = "Q01")
        private String questionCode;
        @Schema(description = "题目内容", example = "你是否精力充沛，日常活动后不容易疲劳？")
        private String questionText;
        @Schema(description = "选项编码", example = "D")
        private String optionCode;
        @Schema(description = "选项文字", example = "经常")
        private String optionText;
        @Schema(description = "得分", example = "4")
        private Integer scoreValue;
        @Schema(description = "对应体质编码", example = "qi_xu")
        private String constitutionCode;
    }
}
