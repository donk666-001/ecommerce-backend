package cn.ppsnav.ai.agent.safety;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 安全守卫（服务端权威判断，先于模型执行）。
 * 前端关键词判断只是 UI 演示，真实分流由此处决定。
 */
@Slf4j
@Component
public class AiSafetyGuard {

    // ───── 急症关键词（命中则直接返回急症提示，不调用模型）─────
    private static final List<String> EMERGENCY_KEYWORDS = List.of(
            "胸痛", "心脏骤停", "呼吸困难", "喘不过气", "昏迷", "失去意识",
            "大量出血", "严重出血", "骨折", "高烧不退", "中毒", "煤气中毒",
            "持续剧烈疼痛", "剧烈头痛", "突然偏瘫", "半身不遂", "脑卒中",
            "中风", "溺水", "窒息", "急救", "救护车", "120"
    );

    // ───── 非急症医疗关键词（返回转接卡片，引导 /consultation）─────
    private static final List<String> MEDICAL_KEYWORDS = List.of(
            "胸闷", "心悸", "心跳异常", "持续腹痛", "腹痛", "皮疹",
            "高血压", "糖尿病", "甲状腺", "肝病", "肾病",
            "诊断", "处方", "药物", "用药", "副作用", "剂量",
            "手术", "化疗", "放疗", "癌症", "肿瘤",
            "检查报告", "化验", "CT", "核磁", "B超",
            "症状", "病因", "治疗方案", "哪种药"
    );

    // ───── 常见轻症关键词（命中则返回 MINOR_AILMENT，AI 给建议后附带咨询卡片）─────
    private static final List<String> MINOR_AILMENT_KEYWORDS = List.of(
            // 感冒/流感
            "感冒", "流感", "伤风",
            // 发热
            "发烧", "发热", "低烧", "退烧",
            // 呼吸道
            "咳嗽", "喉咙痛", "咽痛", "嗓子疼", "嗓子痛", "鼻塞", "流鼻涕", "打喷嚏",
            // 消化道
            "腹泻", "拉肚子", "消化不良", "胃胀", "反酸", "胃酸", "恶心", "呕吐", "便秘",
            // 非急症疼痛
            "头疼", "头痛", "牙疼", "牙痛", "肌肉酸痛", "关节酸痛", "关节疼",
            // 皮肤
            "湿疹", "荨麻疹", "痘痘", "痤疮", "皮肤痒", "瘙痒", "皮炎",
            // 过敏
            "过敏", "花粉过敏",
            // 眼/耳
            "眼睛痒", "红眼", "耳朵疼", "耳痛",
            // 其他轻症
            "口腔溃疡", "上火", "头晕", "眩晕"
    );

    /**
     * 判断用户消息的风险等级
     * 检查顺序：急症 > 严重非急症 > 常见轻症 > 一般养生
     */
    public RiskLevel assess(String message) {
        if (message == null || message.isBlank()) {
            return RiskLevel.WELLNESS;
        }
        String normalized = message.toLowerCase();
        for (String kw : EMERGENCY_KEYWORDS) {
            if (normalized.contains(kw)) {
                log.info("[AiSafetyGuard] 命中急症关键词: {}", kw);
                return RiskLevel.EMERGENCY;
            }
        }
        for (String kw : MEDICAL_KEYWORDS) {
            if (normalized.contains(kw)) {
                log.info("[AiSafetyGuard] 命中医疗关键词: {}", kw);
                return RiskLevel.MEDICAL;
            }
        }
        for (String kw : MINOR_AILMENT_KEYWORDS) {
            if (normalized.contains(kw)) {
                log.info("[AiSafetyGuard] 命中轻症关键词: {}", kw);
                return RiskLevel.MINOR_AILMENT;
            }
        }
        return RiskLevel.WELLNESS;
    }

    /**
     * 后置输出检查：检测模型输出中是否包含医疗违规表达
     * 命中时返回需要替换的安全兜底文案，否则返回 null
     */
    public String checkOutput(String modelOutput) {
        if (modelOutput == null) return null;
        String lower = modelOutput.toLowerCase();
        // 检测疾病确定性诊断表达
        if (lower.contains("你患有") || lower.contains("诊断为") || lower.contains("确定是")) {
            log.warn("[AiSafetyGuard] 输出后置检查命中违规表达，执行替换");
            return "根据你描述的情况，建议前往专业医疗机构进行进一步检查，AI 管家不作疾病诊断。仅供日常养生参考，不替代专业医疗建议。";
        }
        return null;
    }
}
