package cn.ppsnav.api.ai.client.fallback;

import cn.ppsnav.api.ai.client.AiFeignClient;
import cn.ppsnav.api.ai.dto.AiChatRequestDTO;
import cn.ppsnav.api.ai.dto.AiChatResponseDTO;
import cn.ppsnav.api.ai.dto.AiSummaryDTO;
import cn.ppsnav.api.ai.dto.AiSummaryRequestDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.List;

public class AiFeignClientFallbackFactory implements FallbackFactory<AiFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(AiFeignClientFallbackFactory.class);

    @Override
    public AiFeignClient create(Throwable cause) {
        return new AiFeignClient() {
            @Override
            public Result<AiChatResponseDTO> chat(AiChatRequestDTO request) {
                Long sessionId = request == null ? null : request.getSessionId();
                log.warn("[SentinelFallback] ec-ai chat unavailable, sessionId={}", sessionId, cause);
                return Result.success(new AiChatResponseDTO()
                        .setContent("AI 服务暂时繁忙，已为你保留会话，可以稍后重试或直接转人工医生。")
                        .setFinishReason("fallback"));
            }

            @Override
            public Result<AiSummaryDTO> generateSummary(AiSummaryRequestDTO request) {
                Long sessionId = request == null ? null : request.getSessionId();
                log.warn("[SentinelFallback] ec-ai summary unavailable, sessionId={}", sessionId, cause);
                return Result.success(new AiSummaryDTO()
                        .setMainComplaint("待医生进一步确认")
                        .setCourseOfDisease("AI 服务降级，未能生成完整预问诊小结")
                        .setSymptoms(List.of())
                        .setTrigger("未提取")
                        .setRiskLevel("low")
                        .setSuggestionDirection("建议医生查看原始聊天记录并补充问诊"));
            }
        };
    }
}
