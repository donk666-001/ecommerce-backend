package cn.ppsnav.api.product.client.fallback;

import org.springframework.context.annotation.Bean;

public class ProductFeignClientFallbackConfiguration {

    @Bean
    public ProductFeignClientFallbackFactory productFeignClientFallbackFactory() {
        return new ProductFeignClientFallbackFactory();
    }
}
