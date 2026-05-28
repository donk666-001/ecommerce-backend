package cn.ppsnav.content.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@Schema(description = "统一量表最近一次测试返回")
public class PsychologicalScaleLatestVO {
    @Schema(description = "测试日期", example = "2026-05-27")
    private LocalDate testDate;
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
}
