package cn.ppsnav.product.service;

import cn.ppsnav.product.model.dto.ProductCategoryDTO;
import cn.ppsnav.product.model.entity.ProductCategory;
import cn.ppsnav.product.model.vo.ProductCategoryVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 商品类别业务接口
 */
public interface ProductCategoryService extends IService<ProductCategory> {

    /**
     * 创建商品类别
     *
     * @param dto 类别信息
     * @return 类别VO
     */
    ProductCategoryVO createCategory(ProductCategoryDTO dto);

    /**
     * 更新商品类别
     *
     * @param id  类别ID
     * @param dto 类别信息
     * @return 类别VO
     */
    ProductCategoryVO updateCategory(Long id, ProductCategoryDTO dto);

    /**
     * 删除商品类别（软删除）
     *
     * @param id 类别ID
     */
    void deleteCategory(Long id);

    /**
     * 查询商品类别详情
     *
     * @param id 类别ID
     * @return 类别VO
     */
    ProductCategoryVO getCategoryById(Long id);

    /**
     * 分页查询商品类别列表
     *
     * @param page   页码
     * @param size   每页条数
     * @param status 状态筛选（null=全部）
     * @return 分页结果
     */
    Page<ProductCategoryVO> listCategories(int page, int size, Integer status);

    /**
     * 获取所有启用的商品类别
     *
     * @return 类别VO列表
     */
    java.util.List<ProductCategoryVO> listActiveCategories();
}
