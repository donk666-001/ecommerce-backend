package cn.ppsnav.ai.service.impl;

import cn.ppsnav.ai.model.dto.AiChatRequest;
import cn.ppsnav.ai.model.dto.AiSummaryRequest;
import cn.ppsnav.ai.model.vo.AiChatResponse;
import cn.ppsnav.ai.model.vo.AiSummaryVO;
import cn.ppsnav.ai.service.AiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI 服务实现：通过 RestClient 直调 DeepSeek OpenAI 兼容接口
 */
@Slf4j
@Service
public class AiServiceImpl implements AiService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final RestClient restClient;
    private final String model;

    private static final String CHAT_SYSTEM =
            "你是一位专业的中医健康助手，协助执业医师进行前期预问诊。" +
            "友善、专业地收集患者症状信息，不给出具体治疗方案。" +
            "遇到紧急情况提醒立刻就医。回复简洁，不超过 200 字。";

    private static final String SUMMARY_SYSTEM =
            "你是中医预问诊助手。根据对话历史，严格按如下 JSON 格式输出（不含任何其他内容）：\n" +
            "{\"mainComplaint\":\"\",\"courseOfDisease\":\"\",\"symptoms\":[],\"trigger\":\"\"," +
            "\"riskLevel\":\"low|medium|high\",\"suggestionDirection\":\"\"}\n" +
            "注意：对话中未提及的字段（如病程、诱因）请填写「未提及」，不要留空字符串。";

    public AiServiceImpl(
            @Value("${deepseek.base-url:https://api.deepseek.com}") String baseUrl,
            @Value("${deepseek.api-key:sk-placeholder}") String apiKey,
            @Value("${deepseek.model:deepseek-chat}") String model) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
        this.model = model;
    }

    @Override
    public AiChatResponse chat(AiChatRequest request) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", CHAT_SYSTEM));

        if (request.getMessages() != null) {
            for (AiChatRequest.AiMessage m : request.getMessages()) {
                messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
            }
        }

        String content;
        try {
            content = callDeepSeek(messages, 0.7, 1024);
        } catch (Exception e) {
            log.error("DeepSeek chat 调用失败", e);
            content = "AI 服务暂时不可用，请稍后重试或转接人工医生。";
        }

        AiChatResponse resp = new AiChatResponse();
        resp.setContent(content);
        resp.setFinishReason("stop");
        return resp;
    }

    @Override
    public AiSummaryVO generateSummary(AiSummaryRequest request) {
        StringBuilder conv = new StringBuilder();
        if (request.getMessages() != null) {
            for (AiChatRequest.AiMessage m : request.getMessages()) {
                conv.append("user".equals(m.getRole()) ? "患者" : "AI助手")
                        .append("：").append(m.getContent()).append("\n");
            }
        }

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", SUMMARY_SYSTEM),
                Map.of("role", "user", "content", "对话记录：\n" + conv)
        );

        try {
            String json = callDeepSeek(messages, 0.3, 512);
            // 去掉 DeepSeek 可能包装的 markdown 代码块
            json = json.trim()
                    .replaceAll("^```json\\s*", "")
                    .replaceAll("^```\\s*", "")
                    .replaceAll("```\\s*$", "");
            return OBJECT_MAPPER.readValue(json, AiSummaryVO.class);
        } catch (Exception e) {
            log.warn("AI 小结生成失败，使用兜底数据", e);
            AiSummaryVO fallback = new AiSummaryVO();
            fallback.setMainComplaint("用户描述的不适症状（AI 解析失败，请医生补充）");
            fallback.setCourseOfDisease("待医生进一步确认");
            fallback.setSymptoms(List.of());
            fallback.setTrigger("暂无明确诱因");
            fallback.setRiskLevel("low");
            fallback.setSuggestionDirection("建议由医生进一步问诊");
            return fallback;
        }
    }

    /** 向 DeepSeek 发送 chat/completions 请求，返回第一条回复内容 */
    @SuppressWarnings("unchecked")
    private String callDeepSeek(List<Map<String, String>> messages, double temperature, int maxTokens) {
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", messages,
                "temperature", temperature,
                "max_tokens", maxTokens
        );

        Map<?, ?> response = restClient.post()
                .uri("/v1/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null) throw new IllegalStateException("DeepSeek 返回空响应");

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) throw new IllegalStateException("DeepSeek choices 为空");

        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null) throw new IllegalStateException("DeepSeek message 为空");

        return (String) message.get("content");
    }
}
