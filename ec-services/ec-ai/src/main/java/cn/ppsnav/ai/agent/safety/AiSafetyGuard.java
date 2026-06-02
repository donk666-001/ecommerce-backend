package cn.ppsnav.ai.agent.safety;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Server-side safety guard that determines whether a message should go through
 * emergency handling, direct medical transfer, or the minor-ailment flow.
 */
@Slf4j
@Component
public class AiSafetyGuard {

    private static final List<String> EMERGENCY_KEYWORDS = List.of(
            "胸痛", "心脏骤停", "呼吸困难", "喘不过气", "昏迷", "失去意识",
            "大量出血", "严重出血", "骨折", "高烧不退", "中毒", "煤气中毒",
            "持续剧烈疼痛", "剧烈头痛", "突然偏瘫", "半身不遂", "脑卒中",
            "中风", "溺水", "窒息", "急救", "救护车", "120"
    );

    /**
     * Strong medical keywords should still go directly to consultation, even if
     * the sentence also contains a common mild symptom.
     */
    private static final List<String> SERIOUS_MEDICAL_KEYWORDS = List.of(
            "胸闷", "心悸", "心跳异常", "持续腹痛", "腹痛", "皮疹",
            "高血压", "糖尿病", "甲状腺", "肝病", "肾病",
            "处方", "药物", "用药", "副作用", "剂量",
            "手术", "化疗", "放疗", "癌症", "肿瘤",
            "检查报告", "化验", "ct", "核磁", "mri", "b超",
            "治疗方案", "哪种药"
    );

    /**
     * Generic diagnosis wording alone should still be classified as medical,
     * but if the same message clearly describes a common minor ailment we let
     * it enter the "analysis text + consultation card" flow.
     */
    private static final List<String> GENERIC_MEDICAL_KEYWORDS = List.of(
            "诊断", "病情", "症状", "病因"
    );

    private static final List<String> MINOR_AILMENT_KEYWORDS = List.of(
            "感冒", "流感", "伤风",
            "发烧", "发热", "低烧", "退烧",
            "咳嗽", "喉咙痛", "咽痛", "嗓子疼", "嗓子痛", "鼻塞", "流鼻涕", "打喷嚏",
            "腹泻", "拉肚子", "消化不良", "胃胀", "反酸", "胃酸", "恶心", "呕吐", "便秘",
            "头疼", "头痛", "牙疼", "牙痛", "肌肉酸痛", "关节酸痛", "关节痛",
            "湿疹", "荨麻疹", "痘痘", "痱疹", "皮肤痒", "瘙痒", "皮炎",
            "过敏", "花粉过敏",
            "眼睛痛", "红眼", "耳朵疼", "耳痛",
            "口腔溃疡", "上火", "头晕", "眩晕"
    );

    /**
     * Priority:
     * 1. Emergency
     * 2. Serious medical
     * 3. Minor ailment
     * 4. Generic medical wording
     * 5. Wellness
     */
    public RiskLevel assess(String message) {
        if (message == null || message.isBlank()) {
            return RiskLevel.WELLNESS;
        }

        String normalized = message.toLowerCase();

        String matchedEmergency = findFirstMatch(normalized, EMERGENCY_KEYWORDS);
        if (matchedEmergency != null) {
            log.info("[AiSafetyGuard] matched emergency keyword: {}", matchedEmergency);
            return RiskLevel.EMERGENCY;
        }

        String matchedSeriousMedical = findFirstMatch(normalized, SERIOUS_MEDICAL_KEYWORDS);
        if (matchedSeriousMedical != null) {
            log.info("[AiSafetyGuard] matched serious medical keyword: {}", matchedSeriousMedical);
            return RiskLevel.MEDICAL;
        }

        String matchedMinorAilment = findFirstMatch(normalized, MINOR_AILMENT_KEYWORDS);
        if (matchedMinorAilment != null) {
            log.info("[AiSafetyGuard] matched minor ailment keyword: {}", matchedMinorAilment);
            return RiskLevel.MINOR_AILMENT;
        }

        String matchedGenericMedical = findFirstMatch(normalized, GENERIC_MEDICAL_KEYWORDS);
        if (matchedGenericMedical != null) {
            log.info("[AiSafetyGuard] matched generic medical keyword: {}", matchedGenericMedical);
            return RiskLevel.MEDICAL;
        }

        return RiskLevel.WELLNESS;
    }

    /**
     * Post-generation check for unsafe diagnostic wording.
     */
    public String checkOutput(String modelOutput) {
        if (modelOutput == null) {
            return null;
        }

        String lower = modelOutput.toLowerCase();
        if (lower.contains("你患有") || lower.contains("诊断为") || lower.contains("确定是")) {
            log.warn("[AiSafetyGuard] unsafe diagnosis wording detected in model output");
            return "根据你描述的情况，建议前往专业医疗机构进一步检查，AI 管家不能替代医生做疾病诊断。仅供日常养生参考，不替代专业医疗建议。";
        }
        return null;
    }

    private String findFirstMatch(String normalizedMessage, List<String> keywords) {
        for (String keyword : keywords) {
            if (normalizedMessage.contains(keyword)) {
                return keyword;
            }
        }
        return null;
    }
}
