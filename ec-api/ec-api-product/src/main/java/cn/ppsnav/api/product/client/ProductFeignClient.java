package cn.ppsnav.api.product.client;

import cn.ppsnav.api.product.client.fallback.ProductFeignClientFallbackConfiguration;
import cn.ppsnav.api.product.client.fallback.ProductFeignClientFallbackFactory;
import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.api.product.dto.ProductRecommendationDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        name = "ec-product",
        contextId = "productFeignClient",
        path = "/internal/products",
        fallbackFactory = ProductFeignClientFallbackFactory.class,
        configuration = ProductFeignClientFallbackConfiguration.class
)
public interface ProductFeignClient {

    @GetMapping("/search")
    Result<List<ProductRecommendationDTO>> searchProducts(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "limit", defaultValue = "5") Integer limit);

    @PostMapping("/customer-service-agents/upsert")
    Result<Void> upsertCustomerServiceAgent(
            @RequestBody CustomerServiceAgentUpsertDTO dto);
}
