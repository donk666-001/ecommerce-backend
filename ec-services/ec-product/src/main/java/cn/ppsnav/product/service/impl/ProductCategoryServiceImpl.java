package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.ProductCategoryMapper;
import cn.ppsnav.product.model.dto.ProductCategoryDTO;
import cn.ppsnav.product.model.entity.ProductCategory;
import cn.ppsnav.product.model.vo.ProductCategoryVO;
import cn.ppsnav.product.service.ProductCategoryService;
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
 * 商品类别业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCategoryServiceImpl extends ServiceImpl<ProductCategoryMapper, ProductCategory> implements ProductCategoryService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductCategoryVO createCategory(ProductCategoryDTO dto) {
        log.info("创建商品类别：{}", dto.getName());

        // 检查类别名称是否已存在
        boolean exists = lambdaQuery()
                .eq(ProductCategory::getName, dto.getName())
                .isNull(ProductCategory::getDeletedAt)
                .exists();
        if (exists) {
            throw new BusinessException(400, "类别名称已存在");
        }

        // 构建实体
        ProductCategory category = new ProductCategory()
                .setName(dto.getName())
                .setDescription(dto.getDescription())
                .setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .setStatus(dto.getStatus() != null ? dto.getStatus() : 1);

        // 保存
        save(category);
        log.info("商品类别创建成功，ID：{}", category.getId());

        return new ProductCategoryVO(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductCategoryVO updateCategory(Long id, ProductCategoryDTO dto) {
        log.info("更新商品类别，ID：{}", id);

        // 查询类别是否存在
        ProductCategory category = getById(id);
        if (category == null || category.getDeletedAt() != null) {
            throw new BusinessException(404, "类别不存在");
        }

        // 如果修改了名称，检查新名称是否与其他类别重复
        if (dto.getName() != null && !dto.getName().equals(category.getName())) {
            boolean exists = lambdaQuery()
                    .eq(ProductCategory::getName, dto.getName())
                    .ne(ProductCategory::getId, id)
                    .isNull(ProductCategory::getDeletedAt)
                    .exists();
            if (exists) {
                throw new BusinessException(400, "类别名称已存在");
            }
        }

        // 更新字段
        LambdaUpdateWrapper<ProductCategory> wrapper = new LambdaUpdateWrapper<ProductCategory>()
                .eq(ProductCategory::getId, id)
                .isNull(ProductCategory::getDeletedAt);

        if (dto.getName() != null) {
            wrapper.set(ProductCategory::getName, dto.getName());
        }
        if (dto.getDescription() != null) {
            wrapper.set(ProductCategory::getDescription, dto.getDescription());
        }
        if (dto.getSortOrder() != null) {
            wrapper.set(ProductCategory::getSortOrder, dto.getSortOrder());
        }
        if (dto.getStatus() != null) {
            wrapper.set(ProductCategory::getStatus, dto.getStatus());
        }

        update(wrapper);

        // 重新查询并返回
        ProductCategory updated = getById(id);
        return new ProductCategoryVO(updated);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        log.info("删除商品类别，ID：{}", id);

        ProductCategory category = getById(id);
        if (category == null || category.getDeletedAt() != null) {
            throw new BusinessException(404, "类别不存在");
        }

        // 软删除
        boolean updated = lambdaUpdate()
                .eq(ProductCategory::getId, id)
                .set(ProductCategory::getDeletedAt, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }

        log.info("商品类别删除成功，ID：{}", id);
    }

    @Override
    public ProductCategoryVO getCategoryById(Long id) {
        ProductCategory category = getById(id);
        if (category == null || category.getDeletedAt() != null) {
            throw new BusinessException(404, "类别不存在");
        }
        return new ProductCategoryVO(category);
    }

    @Override
    public Page<ProductCategoryVO> listCategories(int page, int size, Integer status) {
        Page<ProductCategory> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<ProductCategory>()
                .isNull(ProductCategory::getDeletedAt)
                .orderByAsc(ProductCategory::getSortOrder)
                .orderByDesc(ProductCategory::getCreatedAt);

        if (status != null) {
            wrapper.eq(ProductCategory::getStatus, status);
        }

        Page<ProductCategory> result = page(pageParam, wrapper);

        // 转换为 VO
        Page<ProductCategoryVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<ProductCategoryVO> voList = result.getRecords().stream()
                .map(ProductCategoryVO::new)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public List<ProductCategoryVO> listActiveCategories() {
        List<ProductCategory> categories = lambdaQuery()
                .eq(ProductCategory::getStatus, 1)
                .isNull(ProductCategory::getDeletedAt)
                .orderByAsc(ProductCategory::getSortOrder)
                .list();

        return categories.stream()
                .map(ProductCategoryVO::new)
                .collect(Collectors.toList());
    }
}
