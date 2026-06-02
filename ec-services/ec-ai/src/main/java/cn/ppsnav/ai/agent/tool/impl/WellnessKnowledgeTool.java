package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ControlledToolExecutor;
import cn.ppsnav.ai.agent.tool.ToolContextHolder;
import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.WellnessKnowledgeDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeQueryDTO;
import cn.ppsnav.common.core.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 养生知识检索 Tool（关系型数据库，向量库后续替换实现）。
 * limit 最大 5，超出时截断。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WellnessKnowledgeTool {

    private final ContentFeignClient contentFeignClient;
    private final ControlledToolExecutor executor;

    @Tool(name = "searchWellnessKnowledge",
          description = "从养生知识库检索节气养生、食疗方等内容，返回标题、摘要和来源引用。参数：query（检索词），tags（标签过滤，可选列表），limit（最多返回条数，最大5）。")
    public ToolExecutionResult searchWellnessKnowledge(String query, List<String> tags, Integer limit) {
        Long userId = ToolContextHolder.getUserId();
        String requestId = ToolContextHolder.getRequestId();
        int validLimit = (limit != null && limit > 0) ? Math.min(limit, 5) : 5;

        return executor.execute("WellnessKnowledgeTool", requestId, userId, () -> {
            WellnessKnowledgeQueryDTO req = new WellnessKnowledgeQueryDTO();
            req.setQuery(query);
            req.setTags(tags);
            req.setLimit(validLimit);
            Result<List<WellnessKnowledgeDTO>> result = contentFeignClient.searchWellnessKnowledge(req);
            if (result == null || !result.isSuccess()) {
                return ToolExecutionResult.fail("AI_TOOL_FAILED", "养生知识检索暂时不可用，将提供通用建议", true);
            }
            List<WellnessKnowledgeDTO> data = result.getData();
            return ToolExecutionResult.ok(data != null ? data : List.of());
        });
    }
}
