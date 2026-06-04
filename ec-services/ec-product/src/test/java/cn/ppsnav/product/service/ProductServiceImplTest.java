package cn.ppsnav.product.service;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.ProductMapper;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ProductCategoryService categoryService;

    @InjectMocks
    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productService, "baseMapper", productMapper);
    }

    @Test
    void deductStock_商品不存在_抛出异常() {
        when(productMapper.selectById(99L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> productService.deductStock(99L, 1));
    }

    @Test
    void deductStock_库存不足_抛出异常() {
        Product product = new Product();
        product.setId(1L);
        product.setStock(0);
        product.setStatus(1);
        when(productMapper.selectById(1L)).thenReturn(product);
        when(productMapper.update(any(), any())).thenReturn(0);

        assertThrows(BusinessException.class, () -> productService.deductStock(1L, 5));
    }
}
