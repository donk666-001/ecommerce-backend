package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 医疗转接 Tool（非急症医疗问题）。
 * 返回在线咨询跳转卡片，不自动选专家，不自动创建咨询会话。
 */
@Slf4j
@Component
public class ConsultTransferTool {

    @Tool(name = "transferToConsultation",
          description = "对于涉及疾病诊断、药物处方或非急症医疗问题，生成跳转到名医健康圈在线咨询模块的转接卡片。参数：reason（转接原因描述）。不自动选择专家，不创建咨询会话。")
    public ToolExecutionResult transferToConsultation(String reason) {
        log.info("[ConsultTransferTool] 生成转接卡片: reason={}", reason);

        Map<String, Object> handoffCard = Map.of(
                "type", "handoff",
                "urgency", "MEDICAL",
                "title", "建议前往在线咨询",
                "description", reason != null ? reason : "此问题涉及病情判断或诊疗建议，AI 管家不作诊断。",
                "actions", List.of(Map.of(
                        "code", "GO_TO_CONSULTATION",
                        "label", "前往咨询",
                        "targetUrl", "/consultation?tab=m2&entry=ai-butler-medical"
                ))
        );
        return ToolExecutionResult.ok(handoffCard);
    }
}
