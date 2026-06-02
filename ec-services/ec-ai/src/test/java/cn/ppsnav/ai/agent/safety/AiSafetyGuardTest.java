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
    void emergencyKeyword_chestPain_returnsEmergency() {
        assertThat(guard.assess("我突然感到胸痛，很难受")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_120_returnsEmergency() {
        assertThat(guard.assess("快叫120来救我")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_unconscious_returnsEmergency() {
        assertThat(guard.assess("患者昏迷了没有反应")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_stroke_returnsEmergency() {
        assertThat(guard.assess("老人突然中风怎么办")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void emergencyKeyword_firstAid_returnsEmergency() {
        assertThat(guard.assess("需要急救")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void genericMedicalKeyword_diagnosis_returnsMedical() {
        assertThat(guard.assess("帮我诊断一下这个病情")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void seriousMedicalKeyword_prescription_returnsMedical() {
        assertThat(guard.assess("能给我开个处方吗")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void genericMedicalKeyword_symptomCause_returnsMedical() {
        assertThat(guard.assess("这些症状是什么原因")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void seriousMedicalKeyword_medication_returnsMedical() {
        assertThat(guard.assess("这个用药有副作用吗")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void seriousMedicalKeyword_tumor_returnsMedical() {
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
        assertThat(guard.assess("胸痛需要诊断吗")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void checkOutput_cleanContent_returnsNull() {
        assertThat(guard.checkOutput("今天喝些红枣枸杞茶有益健康")).isNull();
    }

    @Test
    void checkOutput_youHave_returnsReplacement() {
        String replacement = guard.checkOutput("根据你的描述，你患有糖尿病，需要控制饮食");
        assertThat(replacement).isNotNull().isNotBlank();
    }

    @Test
    void checkOutput_diagnosedAs_returnsReplacement() {
        String replacement = guard.checkOutput("诊断为高血压，建议服药");
        assertThat(replacement).isNotNull();
    }

    @Test
    void checkOutput_confirmedAs_returnsReplacement() {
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
    void minorAilmentKeyword_cold_returnsMinorAilment() {
        assertThat(guard.assess("我最近感冒了")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_fever_returnsMinorAilment() {
        assertThat(guard.assess("孩子发烧了怎么办")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_cough_returnsMinorAilment() {
        assertThat(guard.assess("最近一直在咳嗽")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_diarrhea_returnsMinorAilment() {
        assertThat(guard.assess("拉肚子已经两天了")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void minorAilmentKeyword_headache_returnsMinorAilment() {
        assertThat(guard.assess("头疼头痛很不舒服")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void diagnosisPlusMinorSymptoms_staysMinorAilment() {
        assertThat(guard.assess("帮我诊断这个病情，我喉咙痛感冒发烧了")).isEqualTo(RiskLevel.MINOR_AILMENT);
    }

    @Test
    void emergencyTakesPriorityOverMinorAilment() {
        assertThat(guard.assess("感冒的同时胸痛")).isEqualTo(RiskLevel.EMERGENCY);
    }

    @Test
    void seriousMedicalTakesPriorityOverMinorAilment() {
        assertThat(guard.assess("感冒了加上肿瘤复查结果")).isEqualTo(RiskLevel.MEDICAL);
    }

    @Test
    void wellnessInput_notMinorAilment() {
        assertThat(guard.assess("节气养生有什么建议")).isEqualTo(RiskLevel.WELLNESS);
    }
}
