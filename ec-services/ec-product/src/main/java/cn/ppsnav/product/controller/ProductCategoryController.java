package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.dto.ProductCategoryDTO;
import cn.ppsnav.product.model.vo.ProductCategoryVO;
import cn.ppsnav.product.service.ProductCategoryService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商品类别控制器
 */
@Slf4j
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
@Tag(name = "商品类别", description = "商品类别管理接口")
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    @PostMapping
    @Operation(summary = "创建商品类别", description = "创建新的商品类别")
    public Result<ProductCategoryVO> createCategory(@Valid @RequestBody ProductCategoryDTO dto) {
        log.info("接收到创建商品类别请求");
        ProductCategoryVO vo = categoryService.createCategory(dto);
        return Result.success(vo);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新商品类别", description = "更新指定商品类别信息")
    public Result<ProductCategoryVO> updateCategory(@PathVariable Long id, @Valid @RequestBody ProductCategoryDTO dto) {
        log.info("接收到更新商品类别请求，ID：{}", id);
        ProductCategoryVO vo = categoryService.updateCategory(id, dto);
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品类别", description = "软删除指定商品类别")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        log.info("接收到删除商品类别请求，ID：{}", id);
        categoryService.deleteCategory(id);
        return Result.success();
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询商品类别详情", description = "根据ID查询商品类别详细信息")
    public Result<ProductCategoryVO> getCategoryById(@PathVariable Long id) {
        log.info("接收到查询商品类别请求，ID：{}", id);
        ProductCategoryVO vo = categoryService.getCategoryById(id);
        return Result.success(vo);
    }

    @GetMapping
    @Operation(summary = "分页查询商品类别列表", description = "支持按状态筛选，按排序权重升序排列")
    public Result<Page<ProductCategoryVO>> listCategories(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        log.info("接收到分页查询商品类别请求");
        Page<ProductCategoryVO> result = categoryService.listCategories(page, size, status);
        return Result.success(result);
    }

    @GetMapping("/active")
    @Operation(summary = "获取所有启用的商品类别", description = "返回所有状态为启用的类别，按排序权重升序")
    public Result<List<ProductCategoryVO>> listActiveCategories() {
        log.info("接收到查询启用商品类别请求");
        List<ProductCategoryVO> result = categoryService.listActiveCategories();
        return Result.success(result);
    }
}
