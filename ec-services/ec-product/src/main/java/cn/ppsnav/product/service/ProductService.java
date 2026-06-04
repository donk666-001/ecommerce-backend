package cn.ppsnav.product.service;

import cn.ppsnav.product.model.dto.ProductDTO;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.vo.ProductVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 商品业务接口
 */
public interface ProductService extends IService<Product> {

    /**
     * 创建商品
     *
     * @param dto 商品信息
     * @return 商品VO
     */
    ProductVO createProduct(ProductDTO dto);

    /**
     * 更新商品信息
     *
     * @param id  商品ID
     * @param dto 商品信息
     * @return 商品VO
     */
    ProductVO updateProduct(Long id, ProductDTO dto);

    /**
     * 删除商品（软删除）
     *
     * @param id 商品ID
     */
    void deleteProduct(Long id);

    /**
     * 查询商品详情
     *
     * @param id 商品ID
     * @return 商品VO
     */
    ProductVO getProductById(Long id);

    /**
     * 分页查询商品列表
     *
     * @param page       页码
     * @param size       每页条数
     * @param categoryId 类别ID筛选（null=全部）
     * @param status     状态筛选（null=全部）
     * @param keyword    关键词搜索（商品名称）
     * @return 分页结果
     */
    Page<ProductVO> listProducts(int page, int size, Long categoryId, Integer status, String keyword);

    /**
     * 根据类别ID查询商品列表
     *
     * @param categoryId 类别ID
     * @return 商品VO列表
     */
    java.util.List<ProductVO> listProductsByCategory(Long categoryId);

    /**
     * 为 AI 商品推荐检索可推荐商品。
     *
     * @param keyword 关键词，可匹配名称、标签、功效、描述
     * @param limit 最大返回条数
     * @return 商品 VO 列表
     */
    java.util.List<ProductVO> searchRecommendationProducts(String keyword, int limit);

    /**
     * 更新商品库存
     *
     * @param productId 商品ID
     * @param stock     新库存数量
     */
    void updateStock(Long productId, Integer stock);

    /**
     * 更新商品销量
     *
     * @param productId 商品ID
     * @param soldCount 新销量
     */
    void updateSoldCount(Long productId, Integer soldCount);

    /**
     * 扣减库存（参与全局事务，使用乐观更新保证并发安全）。
     *
     * @param productId 商品ID
     * @param quantity  扣减数量
     */
    void deductStock(Long productId, Integer quantity);

    /**
     * 还原库存（订单取消或补偿场景使用）。
     *
     * @param productId 商品ID
     * @param quantity  还原数量
     */
    void restoreStock(Long productId, Integer quantity);
}
