package cn.ppsnav.api.ai.client;

import cn.ppsnav.api.ai.dto.AiChatRequestDTO;
import cn.ppsnav.api.ai.dto.AiChatResponseDTO;
import cn.ppsnav.api.ai.dto.AiSummaryDTO;
import cn.ppsnav.api.ai.dto.AiSummaryRequestDTO;
import cn.ppsnav.api.ai.client.fallback.AiFeignClientFallbackConfiguration;
import cn.ppsnav.api.ai.client.fallback.AiFeignClientFallbackFactory;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * AI 服务内部 Feign 接口（供 ec-consult 调用）
 */
@FeignClient(
        name = "ec-ai",
        path = "/internal/ai",
        fallbackFactory = AiFeignClientFallbackFactory.class,
        configuration = AiFeignClientFallbackConfiguration.class
)
public interface AiFeignClient {

    /**
     * 发送消息获取 AI 回复（MVP 阶段返回 mock）
     */
    @PostMapping("/chat")
    Result<AiChatResponseDTO> chat(@RequestBody AiChatRequestDTO request);

    /**
     * 生成预问诊小结（转人工时调用）
     */
    @PostMapping("/summary")
    Result<AiSummaryDTO> generateSummary(@RequestBody AiSummaryRequestDTO request);
}
