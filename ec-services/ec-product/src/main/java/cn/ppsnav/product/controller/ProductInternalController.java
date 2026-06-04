package cn.ppsnav.product.controller;

import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.api.product.dto.ProductBasicDTO;
import cn.ppsnav.api.product.dto.ProductRecommendationDTO;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.vo.ProductVO;
import cn.ppsnav.product.service.CustomerServiceAgentService;
import cn.ppsnav.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品服务内部接口，仅供服务间调用。
 */
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
public class ProductInternalController {

    private final ProductService productService;
    private final CustomerServiceAgentService customerServiceAgentService;

    @GetMapping("/{id}")
    public Result<ProductBasicDTO> getProduct(@PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null || product.getDeletedAt() != null) {
            return Result.failed(404, "商品不存在");
        }
        return Result.success(toBasicDto(product));
    }

    @PostMapping("/{id}/deduct-stock")
    public Result<Void> deductStock(@PathVariable Long id, @RequestParam Integer quantity) {
        productService.deductStock(id, quantity);
        return Result.success();
    }

    @PostMapping("/{id}/restore-stock")
    public Result<Void> restoreStock(@PathVariable Long id, @RequestParam Integer quantity) {
        productService.restoreStock(id, quantity);
        return Result.success();
    }

    @GetMapping("/search")
    public Result<List<ProductRecommendationDTO>> searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "5") Integer limit
    ) {
        List<ProductRecommendationDTO> data = productService
                .searchRecommendationProducts(keyword, limit == null ? 5 : limit)
                .stream()
                .map(this::toRecommendationDto)
                .toList();
        return Result.success(data);
    }

    @PostMapping("/customer-service-agents/upsert")
    public Result<Void> upsertCustomerServiceAgent(@RequestBody CustomerServiceAgentUpsertDTO dto) {
        customerServiceAgentService.upsertFromUserRole(dto);
        return Result.success();
    }

    private ProductBasicDTO toBasicDto(Product product) {
        ProductBasicDTO dto = new ProductBasicDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setImage(product.getImage());
        dto.setDiscountPrice(product.getDiscountPrice());
        dto.setStock(product.getStock());
        dto.setStatus(product.getStatus());
        return dto;
    }

    private ProductRecommendationDTO toRecommendationDto(ProductVO product) {
        return new ProductRecommendationDTO()
                .setId(product.getId())
                .setName(product.getName())
                .setImage(product.getImage())
                .setTags(product.getTags())
                .setOriginalPrice(product.getOriginalPrice())
                .setDiscountPrice(product.getDiscountPrice())
                .setEfficacy(product.getEfficacy())
                .setDescription(product.getDescription())
                .setCategoryName(product.getCategoryName())
                .setTargetUrl("/shop?open=p" + product.getId());
    }
}
