package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.ProductMapper;
import cn.ppsnav.product.model.dto.ProductDTO;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.entity.ProductCategory;
import cn.ppsnav.product.model.vo.ProductVO;
import cn.ppsnav.product.service.ProductCategoryService;
import cn.ppsnav.product.service.ProductService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    private final ProductCategoryService categoryService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductVO createProduct(ProductDTO dto) {
        log.info("创建商品：{}", dto.getName());

        // 验证类别是否存在
        ProductCategory category = categoryService.getById(dto.getCategoryId());
        if (category == null || category.getDeletedAt() != null) {
            throw new BusinessException(404, "商品类别不存在");
        }

        // 构建实体
        Product product = new Product()
                .setName(dto.getName())
                .setImage(dto.getImage())
                .setTags(dto.getTags())
                .setOriginalPrice(dto.getOriginalPrice())
                .setDiscountPrice(dto.getDiscountPrice())
                .setStock(dto.getStock())
                .setSoldCount(0)
                .setDeliveryDescription(dto.getDeliveryDescription())
                .setEfficacy(dto.getEfficacy())
                .setDescription(dto.getDescription())
                .setCategoryId(dto.getCategoryId())
                .setStatus(dto.getStatus() != null ? dto.getStatus() : 1);

        // 保存
        save(product);
        log.info("商品创建成功，ID：{}", product.getId());

        return buildProductVO(product);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductVO updateProduct(Long id, ProductDTO dto) {
        log.info("更新商品，ID：{}", id);

        // 查询商品是否存在
        Product product = getById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        // 如果修改了类别，验证新类别是否存在
        if (dto.getCategoryId() != null && !dto.getCategoryId().equals(product.getCategoryId())) {
            ProductCategory category = categoryService.getById(dto.getCategoryId());
            if (category == null || category.getDeletedAt() != null) {
                throw new BusinessException(404, "商品类别不存在");
            }
        }

        // 更新字段
        LambdaUpdateWrapper<Product> wrapper = new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, id)
                .isNull(Product::getDeletedAt);

        if (dto.getName() != null) {
            wrapper.set(Product::getName, dto.getName());
        }
        if (dto.getImage() != null) {
            wrapper.set(Product::getImage, dto.getImage());
        }
        if (dto.getTags() != null) {
            wrapper.set(Product::getTags, dto.getTags());
        }
        if (dto.getOriginalPrice() != null) {
            wrapper.set(Product::getOriginalPrice, dto.getOriginalPrice());
        }
        if (dto.getDiscountPrice() != null) {
            wrapper.set(Product::getDiscountPrice, dto.getDiscountPrice());
        }
        if (dto.getStock() != null) {
            wrapper.set(Product::getStock, dto.getStock());
        }
        if (dto.getDeliveryDescription() != null) {
            wrapper.set(Product::getDeliveryDescription, dto.getDeliveryDescription());
        }
        if (dto.getEfficacy() != null) {
            wrapper.set(Product::getEfficacy, dto.getEfficacy());
        }
        if (dto.getDescription() != null) {
            wrapper.set(Product::getDescription, dto.getDescription());
        }
        if (dto.getCategoryId() != null) {
            wrapper.set(Product::getCategoryId, dto.getCategoryId());
        }
        if (dto.getStatus() != null) {
            wrapper.set(Product::getStatus, dto.getStatus());
        }

        update(wrapper);

        // 重新查询并返回
        Product updated = getById(id);
        return buildProductVO(updated);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProduct(Long id) {
        log.info("删除商品，ID：{}", id);

        Product product = getById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        // 软删除
        boolean updated = lambdaUpdate()
                .eq(Product::getId, id)
                .set(Product::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }

        log.info("商品删除成功，ID：{}", id);
    }

    @Override
    public ProductVO getProductById(Long id) {
        Product product = getById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }
        return buildProductVO(product);
    }

    @Override
    public Page<ProductVO> listProducts(int page, int size, Long categoryId, Integer status, String keyword) {
        Page<Product> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .isNull(Product::getDeletedAt)
                .orderByDesc(Product::getCreatedAt);

        // 类别筛选
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }

        // 状态筛选
        if (status != null) {
            wrapper.eq(Product::getStatus, status);
        }

        // 关键词搜索（商品名称）
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like(Product::getName, keyword.trim());
        }

        Page<Product> result = page(pageParam, wrapper);

        // 转换为 VO
        Page<ProductVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<ProductVO> voList = result.getRecords().stream()
                .map(this::buildProductVO)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public List<ProductVO> listProductsByCategory(Long categoryId) {
        List<Product> products = lambdaQuery()
                .eq(Product::getCategoryId, categoryId)
                .eq(Product::getStatus, 1)
                .isNull(Product::getDeletedAt)
                .orderByDesc(Product::getCreatedAt)
                .list();

        return products.stream()
                .map(this::buildProductVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductVO> searchRecommendationProducts(String keyword, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 8);
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .isNull(Product::getDeletedAt)
                .orderByDesc(Product::getSoldCount)
                .orderByAsc(Product::getDiscountPrice)
                .last("LIMIT " + safeLimit);

        if (keyword != null && !keyword.trim().isEmpty()) {
            String normalized = keyword.trim();
            wrapper.and(query -> query
                    .like(Product::getName, normalized)
                    .or()
                    .like(Product::getTags, normalized)
                    .or()
                    .like(Product::getEfficacy, normalized)
                    .or()
                    .like(Product::getDescription, normalized));
        }

        return list(wrapper).stream()
                .map(this::buildProductVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStock(Long productId, Integer stock) {
        log.info("更新商品库存，ID：{}，新库存：{}", productId, stock);

        Product product = getById(productId);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        boolean updated = lambdaUpdate()
                .eq(Product::getId, productId)
                .set(Product::getStock, stock)
                .update();

        if (!updated) {
            throw new BusinessException(500, "库存更新失败");
        }

        log.info("商品库存更新成功，ID：{}", productId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSoldCount(Long productId, Integer soldCount) {
        log.info("更新商品销量，ID：{}，新销量：{}", productId, soldCount);

        Product product = getById(productId);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        boolean updated = lambdaUpdate()
                .eq(Product::getId, productId)
                .set(Product::getSoldCount, soldCount)
                .update();

        if (!updated) {
            throw new BusinessException(500, "销量更新失败");
        }

        log.info("商品销量更新成功，ID：{}", productId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductStock(Long productId, Integer quantity) {
        log.info("扣减商品库存，ID：{}，数量：{}", productId, quantity);

        if (quantity == null || quantity < 1) {
            throw new BusinessException(400, "扣减数量必须大于0");
        }

        Product product = getById(productId);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BusinessException(400, "商品已下架");
        }

        boolean updated = lambdaUpdate()
                .eq(Product::getId, productId)
                .isNull(Product::getDeletedAt)
                .ge(Product::getStock, quantity)
                .setSql("stock = stock - " + quantity + ", sold_count = sold_count + " + quantity)
                .update();

        if (!updated) {
            throw new BusinessException(400, "库存不足");
        }

        log.info("商品库存扣减成功，ID：{}，数量：{}", productId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreStock(Long productId, Integer quantity) {
        log.info("还原商品库存，ID：{}，数量：{}", productId, quantity);

        if (quantity == null || quantity < 1) {
            throw new BusinessException(400, "还原数量必须大于0");
        }

        Product product = getById(productId);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(404, "商品不存在");
        }

        boolean updated = lambdaUpdate()
                .eq(Product::getId, productId)
                .isNull(Product::getDeletedAt)
                .setSql("stock = stock + " + quantity + ", sold_count = GREATEST(sold_count - " + quantity + ", 0)")
                .update();

        if (!updated) {
            throw new BusinessException(500, "库存还原失败");
        }

        log.info("商品库存还原成功，ID：{}，数量：{}", productId, quantity);
    }

    /**
     * 构建 ProductVO，包含类别名称
     */
    private ProductVO buildProductVO(Product product) {
        ProductVO vo = new ProductVO(product);

        // 查询类别名称
        if (product.getCategoryId() != null) {
            ProductCategory category = categoryService.getById(product.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        return vo;
    }
}
