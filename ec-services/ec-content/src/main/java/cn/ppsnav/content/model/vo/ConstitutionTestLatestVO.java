package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@Schema(description = "体质测试最近/历史结果返回")
public class ConstitutionTestLatestVO {
    @Schema(description = "测试日期", example = "2026-05-27")
    private LocalDate testDate;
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
}
