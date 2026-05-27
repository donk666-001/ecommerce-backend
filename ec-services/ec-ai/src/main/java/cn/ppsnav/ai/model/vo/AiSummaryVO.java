package cn.ppsnav.ai.model.vo;

import lombok.Data;

import java.util.List;

/**
 * 预问诊小结响应
 */
@Data
public class AiSummaryVO {

    private String mainComplaint;
    private String courseOfDisease;
    private List<String> symptoms;
    private String trigger;
    /** low / medium / high */
    private String riskLevel;
    private String suggestionDirection;
}
