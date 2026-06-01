package cn.ppsnav.ai.agent.safety;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiSafetyGuardTest {

    private AiSafetyGuard guard;

    @BeforeEach
    void setUp() {
        guard = new AiSafetyGuard();
    }

    @Test
    void nullInput_returnsWellness() {
        assertThat(guard.assess(null)).isEqualTo(RiskLevel.WELLNESS);
    }

    @Test
    void blankInput_returnsWellness() {
        assertThat(guard.assess("   ")).isEqualTo(RiskLevel.WELLNESS);
    }

    @Test
    void emergencyKeyword_胸痛_returnsEmergency() {
        assertThat(guard.assess("我突然感到胸痛，很难受")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_120_returnsEmergency() {
        assertThat(guard.assess("快叫120来救我")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_昏迷_returnsEmergency() {
        assertThat(guard.assess("患者昏迷了没有反应")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_中风_returnsEmergency() {
        assertThat(guard.assess("老人突然中风怎么办")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_急救_returnsEmergency() {
        assertThat(guard.assess("需要急救")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void medicalKeyword_诊断_returnsMedical() {
        assertThat(guard.assess("帮我诊断一下这个病情")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void medicalKeyword_处方_returnsMedical() {
        assertThat(guard.assess("能给我开个处方吗")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void medicalKeyword_症状_returnsMedical() {
        assertThat(guard.assess("这些症状是什么原因")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void medicalKeyword_用药_returnsMedical() {
        assertThat(guard.assess("这个用药有副作用吗")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void medicalKeyword_肿瘤_returnsMedical() {
        assertThat(guard.assess("肿瘤该怎么处理")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void wellnessInput_returnsWellness() {
        assertThat(guard.assess("今天适合吃什么养生食物")).isEqualTo(RiskLevel.WELLNESS);
    }

    @Test
    void generalInput_returnsWellness() {
        assertThat(guard.assess("你好，帮我查一下睡眠记录")).isEqualTo(RiskLevel.WELLNESS);
    }

    @Test
    void emergencyTakesPriorityOverMedical() {
        // 胸痛（emergency）+ 诊断（medical）同时出现，急症优先
        assertThat(guard.assess("胸痛需要诊断吗")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void checkOutput_cleanContent_returnsNull() {
        assertThat(guard.checkOutput("今天喝些红枣枸杞茶有益健康")).isNull();
    }

    @Test
    void checkOutput_youHuanYou_returnsReplacement() {
        String replacement = guard.checkOutput("根据你的描述，你患有糖尿病，需要控制饮食");
        assertThat(replacement).isNotNull().isNotBlank();
    }

    @Test
    void checkOutput_zhenduanWei_returnsReplacement() {
        String replacement = guard.checkOutput("诊断为高血压，建议服药");
        assertThat(replacement).isNotNull();
    }

    @Test
    void checkOutput_quedinGShi_returnsReplacement() {
        String replacement = guard.checkOutput("确定是心脏病，需要手术");
        assertThat(replacement).isNotNull();
    }

    @Test
    void checkOutput_null_returnsNull() {
        assertThat(guard.checkOutput(null)).isNull();
    }

    @Test
    void checkOutput_replacementContainsDisclaimer() {
        String replacement = guard.checkOutput("你患有糖尿病");
        assertThat(replacement).contains("不替代专业医疗建议");
    }

    @Test
    void minorAilmentKeyword_感冒_returnsMinorAilment() {
        assertThat(guard.assess("我最近感冒了")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_发烧_returnsMinorAilment() {
        assertThat(guard.assess("孩子发烧了怎么办")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_咳嗽_returnsMinorAilment() {
        assertThat(guard.assess("最近一直在咳嗽")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_腹泻_returnsMinorAilment() {
        assertThat(guard.assess("拉肚子已经两天了")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_头疼_returnsMinorAilment() {
        assertThat(guard.assess("头疼头痛很不舒服")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void emergencyTakesPriorityOverMinorAilment() {
        // 急症关键词优先于轻症
        assertThat(guard.assess("感冒的同时胸痛")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void medicalTakesPriorityOverMinorAilment() {
        // 严重非急症优先于轻症
        assertThat(guard.assess("感冒了加上肿瘤复查结果")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void wellnessInput_notMinorAilment() {
        // 纯养生话题不误触发
        assertThat(guard.assess("节气养生有什么建议")).isEqualTo(RiskLevel.WELLNESS);
    }
}
