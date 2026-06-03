package cn.ppsnav.ai.agent.router;

import cn.ppsnav.ai.agent.safety.AiSafetyGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiIntentRouterTest {

    private AiIntentRouter router;

    @BeforeEach
    void setUp() {
        router = new AiIntentRouter(new AiSafetyGuard());
    }

    @Test
    void nullInput_returnsGeneralChat() {
        assertThat(router.route(null)).isEqualTo(AgentIntent.GENERAL_CHAT);
    }

    @Test
    void blankInput_returnsGeneralChat() {
        assertThat(router.route("   ")).isEqualTo(AgentIntent.GENERAL_CHAT);
    }

    @Test
    void emergencyKeyword_returnsEmergency() {
        assertThat(router.route("我胸痛很厉害")).isEqualTo(AgentIntent.EMERGENCY);
    }

    @Test
    void emergencyKeyword_120_returnsEmergency() {
        assertThat(router.route("帮我叫120")).isEqualTo(AgentIntent.EMERGENCY);
    }

    @Test
    void medicalKeyword_returnsMedicalTransfer() {
        assertThat(router.route("请帮我开个处方")).isEqualTo(AgentIntent.MEDICAL_TRANSFER);
    }

    @Test
    void medicalKeyword_症状_returnsMedicalTransfer() {
        assertThat(router.route("我有这些症状是什么原因")).isEqualTo(AgentIntent.MEDICAL_TRANSFER);
    }

    @Test
    void productKeyword_购买_returnsProductUnavailable() {
        assertThat(router.route("帮我推荐一款可以购买的保健品")).isEqualTo(AgentIntent.PRODUCT_RECOMMENDATION_UNAVAILABLE);
    }

    @Test
    void productKeyword_买什么_returnsProductUnavailable() {
        assertThat(router.route("养生应该买什么")).isEqualTo(AgentIntent.PRODUCT_RECOMMENDATION_UNAVAILABLE);
    }

    @Test
    void sleepKeyword_睡眠分析_returnsSleepAnalysis() {
        assertThat(router.route("帮我做睡眠分析")).isEqualTo(AgentIntent.SLEEP_ANALYSIS);
    }

    @Test
    void sleepKeyword_睡眠质量_returnsSleepAnalysis() {
        assertThat(router.route("我最近睡眠质量很差")).isEqualTo(AgentIntent.SLEEP_ANALYSIS);
    }

    @Test
    void sleepKeyword_失眠_returnsSleepAnalysis() {
        assertThat(router.route("我一直失眠怎么办")).isEqualTo(AgentIntent.SLEEP_ANALYSIS);
    }

    @Test
    void planKeyword_30天计划_returnsPlanGeneration() {
        assertThat(router.route("帮我制定一个30天计划")).isEqualTo(AgentIntent.PLAN_GENERATION);
    }

    @Test
    void planKeyword_养生计划_returnsPlanGeneration() {
        assertThat(router.route("我需要一个养生计划")).isEqualTo(AgentIntent.PLAN_GENERATION);
    }

    @Test
    void wellnessKeyword_养生_returnsWellnessQa() {
        assertThat(router.route("养生应该怎么做")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void wellnessKeyword_体质_returnsWellnessQa() {
        assertThat(router.route("如何改善体质")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void wellnessKeyword_节气_returnsWellnessQa() {
        assertThat(router.route("今天是什么节气，有什么养生建议")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void wellnessKeyword_调理_returnsWellnessQa() {
        assertThat(router.route("如何调理身体")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void generalInput_returnsGeneralChat() {
        assertThat(router.route("今天天气真好")).isEqualTo(AgentIntent.GENERAL_CHAT);
    }

    @Test
    void emergencyTakesPriorityOverProduct() {
        // 急症关键词优先于商品推荐
        assertThat(router.route("胸痛应该购买什么药")).isEqualTo(AgentIntent.EMERGENCY);
    }

    @Test
    void emergencyTakesPriorityOverSleep() {
        assertThat(router.route("昏迷了还有睡眠问题")).isEqualTo(AgentIntent.EMERGENCY);
    }

    @Test
    void medicalTakesPriorityOverProduct() {
        assertThat(router.route("症状怎么治疗，推荐商品")).isEqualTo(AgentIntent.MEDICAL_TRANSFER);
    }

    @Test
    void minorAilmentKeyword_感冒_returnsWellnessQa() {
        assertThat(router.route("我感冒了怎么办")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void minorAilmentKeyword_发烧_returnsWellnessQa() {
        assertThat(router.route("孩子发烧了")).isEqualTo(AgentIntent.WELLNESS_QA);
    }

    @Test
    void emergencyTakesPriorityOverMinorAilment() {
        assertThat(router.route("感冒加上胸痛")).isEqualTo(AgentIntent.EMERGENCY);
    }
}
