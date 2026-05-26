package cn.ppsnav.ai.controller;

import cn.ppsnav.ai.model.dto.AiChatRequest;
import cn.ppsnav.ai.model.dto.AiSummaryRequest;
import cn.ppsnav.ai.model.vo.AiChatResponse;
import cn.ppsnav.ai.model.vo.AiSummaryVO;
import cn.ppsnav.ai.service.AiService;
import cn.ppsnav.common.core.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 内部接口（仅供 ec-consult 通过 Feign 调用）
 */
@RestController
@RequestMapping("/internal/ai")
@RequiredArgsConstructor
public class AiInternalController {

    private final AiService aiService;

    /** AI 对话 */
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        return Result.success(aiService.chat(request));
    }

    /** 预问诊小结生成 */
    @PostMapping("/summary")
    public Result<AiSummaryVO> generateSummary(@RequestBody AiSummaryRequest request) {
        return Result.success(aiService.generateSummary(request));
    }
}
