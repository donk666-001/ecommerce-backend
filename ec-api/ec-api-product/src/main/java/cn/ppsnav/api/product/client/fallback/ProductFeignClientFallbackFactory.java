package cn.ppsnav.api.product.client.fallback;

import cn.ppsnav.api.product.client.ProductFeignClient;
import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.api.product.dto.ProductRecommendationDTO;
import cn.ppsnav.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.List;

public class ProductFeignClientFallbackFactory
        implements FallbackFactory<ProductFeignClient> {

    private static final Logger log =
            LoggerFactory.getLogger(ProductFeignClientFallbackFactory.class);

    @Override
    public ProductFeignClient create(Throwable cause) {
        return new ProductFeignClient() {
            @Override
            public Result<List<ProductRecommendationDTO>> searchProducts(
                    String keyword,
                    Integer limit
            ) {
                log.warn(
                        "[SentinelFallback] ec-product search unavailable, keyword={}, limit={}",
                        keyword,
                        limit,
                        cause
                );
                return Result.failed(503, "商品服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<Void> upsertCustomerServiceAgent(
                    CustomerServiceAgentUpsertDTO dto
            ) {
                log.warn(
                        "[SentinelFallback] ec-product customer-service-agent upsert unavailable, userId={}",
                        dto == null ? null : dto.getUserId(),
                        cause
                );
                return Result.failed(503, "商品服务客服同步暂时不可用，请稍后重试");
            }
        };
    }
}
