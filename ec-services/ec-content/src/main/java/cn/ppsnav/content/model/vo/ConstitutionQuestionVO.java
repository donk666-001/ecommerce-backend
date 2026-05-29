package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "体质问卷题目返回")
public class ConstitutionQuestionVO {
    @Schema(description = "题号", example = "Q01")
    private String questionCode;
    @Schema(description = "题目内容")
    private String questionText;
    @Schema(description = "体质编码", example = "ping_he")
    private String constitutionCode;
    @Schema(description = "排序")
    private Integer sortOrder;
    @Schema(description = "选项列表")
    private List<OptionVO> options;

    @Data
    @Builder
    public static class OptionVO {
        @Schema(description = "选项编码", example = "A")
        private String optionCode;
        @Schema(description = "选项文字", example = "从不")
        private String optionText;
    }
}
