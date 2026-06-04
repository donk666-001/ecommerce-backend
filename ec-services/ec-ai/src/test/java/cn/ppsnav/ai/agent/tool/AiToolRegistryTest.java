package cn.ppsnav.ai.agent.tool;

import cn.ppsnav.ai.agent.router.AgentIntent;
import cn.ppsnav.ai.agent.tool.impl.ConsultTransferTool;
import cn.ppsnav.ai.agent.tool.impl.ProductRecommendationTool;
import cn.ppsnav.ai.agent.tool.impl.SleepDataTool;
import cn.ppsnav.ai.agent.tool.impl.UserProfileTool;
import cn.ppsnav.ai.agent.tool.impl.WellnessKnowledgeTool;
import cn.ppsnav.ai.agent.tool.impl.WellnessPlanTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class AiToolRegistryTest {

    @Mock UserProfileTool userProfileTool;
    @Mock SleepDataTool sleepDataTool;
    @Mock WellnessKnowledgeTool wellnessKnowledgeTool;
    @Mock WellnessPlanTool wellnessPlanTool;
    @Mock ProductRecommendationTool productRecommendationTool;
    @Mock ConsultTransferTool consultTransferTool;

    private AiToolRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AiToolRegistry(userProfileTool, sleepDataTool,
                wellnessKnowledgeTool, wellnessPlanTool,
                productRecommendationTool, consultTransferTool);
    }

    @Test
    void wellnessQa_returnsKnowledgeAndProfile() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.WELLNESS_QA);
        assertThat(tools).containsExactlyInAnyOrder(wellnessKnowledgeTool, userProfileTool);
    }

    @Test
    void sleepAnalysis_usesAgentPrefetchInsteadOfTools() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.SLEEP_ANALYSIS);
        assertThat(tools).isEmpty();
    }

    @Test
    void planGeneration_usesAgentPrefetchInsteadOfTools() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.PLAN_GENERATION);
        assertThat(tools).isEmpty();
    }

    @Test
    void medicalTransfer_returnsConsultTransferOnly() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.MEDICAL_TRANSFER);
        assertThat(tools).containsExactly(consultTransferTool);
    }

    @Test
    void emergency_returnsEmptyList() {
        assertThat(registry.getToolsForIntent(AgentIntent.EMERGENCY)).isEmpty();
    }

    @Test
    void productRecommendation_returnsProfileAndProductTool() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.PRODUCT_RECOMMENDATION);
        assertThat(tools).containsExactlyInAnyOrder(userProfileTool, productRecommendationTool);
    }

    @Test
    void generalChat_returnsWellnessKnowledgeOnly() {
        List<Object> tools = registry.getToolsForIntent(AgentIntent.GENERAL_CHAT);
        assertThat(tools).containsExactly(wellnessKnowledgeTool);
    }

    @Test
    void noIntentAllowsUserProfileWithoutOtherTool() {
        // USER_PROFILE should never be returned alone (design check)
        for (AgentIntent intent : AgentIntent.values()) {
            List<Object> tools = registry.getToolsForIntent(intent);
            if (tools.contains(userProfileTool)) {
                assertThat(tools.size()).isGreaterThan(1);
            }
        }
    }
}
