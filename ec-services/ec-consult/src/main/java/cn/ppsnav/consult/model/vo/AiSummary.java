package cn.ppsnav.consult.model.vo;

import lombok.Data;

import java.util.List;

/**
 * AI 预问诊小结（存入 consult_session.ai_summary JSON 列）
 */
@Data
public class AiSummary {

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
