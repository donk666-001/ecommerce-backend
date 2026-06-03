package cn.ppsnav.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 管家专用配置。
 * 与名医健康圈预问诊完全隔离：
 * - 旧预问诊继续使用 AiServiceImpl 中的 RestClient 直连
 * - AI 管家使用 Spring AI ChatClient，通过 Bean 名称区分
 *
 * DeepSeekChatAutoConfiguration 在 Spring Boot 4.x 中不兼容（依赖已移除的
 * RestClientAutoConfiguration），故在此手动构建 ChatModel Bean。
 */
@Configuration
public class AiButlerConfig {

    /**
     * 显式注册 ObjectMapper：Spring Boot 4.x 中 JacksonAutoConfiguration 条件有变化，
     * 手动提供以确保 Bean 可用。@ConditionalOnMissingBean 保证不与已有 Bean 冲突。
     */
    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }

    /**
     * 手动构建 DeepSeekChatModel，替代不兼容的自动配置。
     */
    @Bean
    public ChatModel chatModel(
            @Value("${deepseek.api-key}") String apiKey,
            @Value("${deepseek.model:deepseek-chat}") String model) {
        DeepSeekApi deepSeekApi = DeepSeekApi.builder()
                .apiKey(apiKey)
                .build();
        DeepSeekChatOptions options = DeepSeekChatOptions.builder()
                .model(model)
                .build();
        return DeepSeekChatModel.builder()
                .deepSeekApi(deepSeekApi)
                .defaultOptions(options)
                .build();
    }

    /**
     * AI 管家主模型 ChatClient（用于 Agent 最终回复和 Tool 调用）
     * 关闭 Spring AI 内部 Tool 自动执行，由 ControlledAgentLoopExecutor 接管
     */
    @Bean("butlerChatClient")
    public ChatClient butlerChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }

    /**
     * 摘要专用 ChatClient（用于 RollingMemoryCompressor，不挂任何 Tool，不发 SSE）
     */
    @Bean("summaryChatClient")
    public ChatClient summaryChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }
}
