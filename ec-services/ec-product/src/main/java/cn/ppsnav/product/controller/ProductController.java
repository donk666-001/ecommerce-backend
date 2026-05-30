package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.ProductDTO;
import cn.ppsnav.product.model.vo.ProductVO;
import cn.ppsnav.product.service.ProductService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商品控制器
 */
@Slf4j
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@Tag(name = "商品", description = "商品管理接口")
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @Operation(summary = "创建商品", description = "创建新的商品信息")
    public Result<ProductVO> createProduct(@Valid @RequestBody ProductDTO dto) {
        log.info("接收到创建商品请求");
        ProductVO vo = productService.createProduct(dto);
        return Result.success(vo);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新商品信息", description = "更新指定商品的详细信息")
    public Result<ProductVO> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductDTO dto) {
        log.info("接收到更新商品请求，ID：{}", id);
        ProductVO vo = productService.updateProduct(id, dto);
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品", description = "软删除指定商品")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        log.info("接收到删除商品请求，ID：{}", id);
        productService.deleteProduct(id);
        return Result.success();
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询商品详情", description = "根据ID查询商品详细信息，包含类别名称")
    public Result<ProductVO> getProductById(@PathVariable Long id) {
        log.info("接收到查询商品请求，ID：{}", id);
        ProductVO vo = productService.getProductById(id);
        return Result.success(vo);
    }

    @GetMapping
    @Operation(summary = "分页查询商品列表", description = "支持按类别、状态、关键词筛选")
    public Result<Page<ProductVO>> listProducts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        log.info("接收到分页查询商品请求");
        Page<ProductVO> result = productService.listProducts(page, size, categoryId, status, keyword);
        return Result.success(result);
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "根据类别查询商品列表", description = "查询指定类别下所有上架的商品")
    public Result<List<ProductVO>> listProductsByCategory(@PathVariable Long categoryId) {
        log.info("接收到按类别查询商品请求，类别ID：{}", categoryId);
        List<ProductVO> result = productService.listProductsByCategory(categoryId);
        return Result.success(result);
    }

    @PutMapping("/{id}/stock")
    @Operation(summary = "更新商品库存", description = "更新指定商品的库存数量")
    public Result<Void> updateStock(@PathVariable Long id, @RequestParam Integer stock) {
        log.info("接收到更新商品库存请求，ID：{}，新库存：{}", id, stock);
        productService.updateStock(id, stock);
        return Result.success();
    }

    @PutMapping("/{id}/sold-count")
    @Operation(summary = "更新商品销量", description = "更新指定商品的已售数量")
    public Result<Void> updateSoldCount(@PathVariable Long id, @RequestParam Integer soldCount) {
        log.info("接收到更新商品销量请求，ID：{}，新销量：{}", id, soldCount);
        productService.updateSoldCount(id, soldCount);
        return Result.success();
    }
}
