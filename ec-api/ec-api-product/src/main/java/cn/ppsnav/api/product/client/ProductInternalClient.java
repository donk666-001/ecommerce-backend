package cn.ppsnav.api.product.client;

import cn.ppsnav.api.product.dto.ProductBasicDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 商品服务内部 Feign 客户端（供 ec-order 调用）。
 */
@FeignClient(name = "ec-product", contextId = "productInternalClient", path = "/internal/products")
public interface ProductInternalClient {

    @GetMapping("/{id}")
    Result<ProductBasicDTO> getProduct(@PathVariable("id") Long id);

    @PostMapping("/{id}/deduct-stock")
    Result<Void> deductStock(@PathVariable("id") Long id, @RequestParam("quantity") Integer quantity);

    @PostMapping("/{id}/restore-stock")
    Result<Void> restoreStock(@PathVariable("id") Long id, @RequestParam("quantity") Integer quantity);
}
