package cn.ppsnav.ai.agent.tool.impl;

import cn.ppsnav.ai.agent.tool.ControlledToolExecutor;
import cn.ppsnav.ai.agent.tool.ToolContextHolder;
import cn.ppsnav.ai.agent.tool.ToolExecutionResult;
import cn.ppsnav.api.product.client.ProductFeignClient;
import cn.ppsnav.api.product.dto.ProductRecommendationDTO;
import cn.ppsnav.common.core.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 商品推荐 Tool。
 * 仅返回商城中真实存在且在售的商品，不允许编造价格、功效和链接。
 */
@Component
@RequiredArgsConstructor
public class ProductRecommendationTool {

    private final ProductFeignClient productFeignClient;
    private final ControlledToolExecutor executor;

    @Tool(
            name = "recommendProducts",
            description = "根据用户需求检索商城中真实可售的养生商品。参数 keyword 用于描述需求，例如 补气、安神、经期调理、助眠茶；limit 只允许 1 到 5。返回真实商品名称、价格、功效、描述、分类和跳转地址。"
    )
    public ToolExecutionResult recommendProducts(String keyword, Integer limit) {
        Long userId = ToolContextHolder.getUserId();
        String requestId = ToolContextHolder.getRequestId();
        int safeLimit = Math.min(Math.max(limit == null ? 4 : limit, 1), 5);
        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        return executor.execute("ProductRecommendationTool", requestId, userId, () -> {
            Result<List<ProductRecommendationDTO>> result = productFeignClient.searchProducts(
                    normalizedKeyword.isEmpty() ? null : normalizedKeyword,
                    safeLimit
            );
            if (result == null || !result.isSuccess() || result.getData() == null) {
                return ToolExecutionResult.fail(
                        "AI_TOOL_FAILED",
                        "商品推荐暂时不可用，请稍后重试",
                        true
                );
            }
            return ToolExecutionResult.ok(Map.of(
                    "keyword", normalizedKeyword,
                    "count", result.getData().size(),
                    "products", result.getData()
            ));
        });
    }
}
