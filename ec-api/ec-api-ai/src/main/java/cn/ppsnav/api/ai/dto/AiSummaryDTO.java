package cn.ppsnav.api.ai.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * AI 预问诊小结响应 DTO
 */
@Data
@Accessors(chain = true)
public class AiSummaryDTO {

    /** 主诉 */
    private String mainComplaint;
    /** 病程描述 */
    private String courseOfDisease;
    /** 症状列表 */
    private List<String> symptoms;
    /** 诱因 */
    private String trigger;
    /** 风险等级：low / medium / high */
    private String riskLevel;
    /** 建议方向 */
    private String suggestionDirection;
}
