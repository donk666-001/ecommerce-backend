package cn.ppsnav.product.config.predefine;

import cn.ppsnav.product.model.entity.ProductCategory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 预定义商品类别配置类
 * 在应用启动时自动创建预定义的商品类别数据
 */
@Component
@Order(1) // 确保类别先创建
public class PredefinedCategoryConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) throws Exception {
        // 检查是否已存在预定义类别
        Long categoryCount = entityManager.createQuery(
                "SELECT COUNT(c) FROM ProductCategory c WHERE c.name IN (:names)", 
                Long.class)
                .setParameter("names", Arrays.asList(
                        "食疗食材类", "养生茶饮", "健康调理类", 
                        "女性养生专区", "中药材", "养生器具"))
                .getSingleResult();

        if (categoryCount < 6) {
            // 创建预定义类别
            List<ProductCategory> predefinedCategories = Arrays.asList(
                    createCategory("食疗食材类", "传统食疗养生食材，药食同源", 1),
                    createCategory("养生茶饮", "各类养生茶包、花草茶", 2),
                    createCategory("健康调理类", "艾灸、足浴等健康调理产品", 3),
                    createCategory("女性养生专区", "专为女性设计的养生产品", 4),
                    createCategory("中药材", "传统中药材及饮片", 5),
                    createCategory("养生器具", "养生相关的工具与器具", 6)
            );

            // 保存预定义类别
            for (ProductCategory category : predefinedCategories) {
                entityManager.persist(category);
            }

            entityManager.flush();
        }
    }

    private ProductCategory createCategory(String name, String description, Integer sortOrder) {
        return new ProductCategory()
                .setName(name)
                .setDescription(description)
                .setSortOrder(sortOrder)
                .setStatus(1);
    }
}
