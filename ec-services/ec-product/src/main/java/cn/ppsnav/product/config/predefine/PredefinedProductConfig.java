package cn.ppsnav.product.config.predefine;

import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.entity.ProductCategory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 预定义商品配置类
 * 在应用启动时自动创建预定义的商品数据
 */
@Component
@Order(2) // 确保在类别创建之后执行
public class PredefinedProductConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) throws Exception {
        // 检查是否已存在预定义商品
        Long productCount = entityManager.createQuery(
                "SELECT COUNT(p) FROM Product p WHERE p.name IN (:names)", 
                Long.class)
                .setParameter("names", Arrays.asList(
                        "枸杞红枣养生茶", "四物汤药膳包", "五黑五谷粉",
                        "艾草足浴包（30包）", "桂圆红枣枸杞茶", "传统艾灸盒",
                        "红糖姜茶（暖宫）", "益母草调理颗粒", "宁夏枸杞 250g",
                        "当归片 100g", "紫砂养生壶", "砭石刮痧板"))
                .getSingleResult();

        if (productCount < 12) {
            // 获取所有类别
            Map<String, ProductCategory> categoryMap = new HashMap<>();
            List<ProductCategory> categories = entityManager.createQuery(
                    "SELECT c FROM ProductCategory c", ProductCategory.class).getResultList();
            for (ProductCategory category : categories) {
                categoryMap.put(category.getName(), category);
            }

            // 创建预定义商品
            List<Product> predefinedProducts = Arrays.asList(
                    // 养生茶饮类
                    createProduct("枸杞红枣养生茶", null, "滋阴,补气",
                            new BigDecimal("38.00"), new BigDecimal("38.00"),
                            520, 1287, null,
                            "养肝明目、补气养血，气郁质兼阴虚体质宜",
                            "精选宁夏中宁枸杞与新疆若羌灰枣，每日 1 包，沸水冲泡 3 分钟即饮。",
                            categoryMap.get("养生茶饮")),

                    createProduct("桂圆红枣枸杞茶", null, "补血,安神",
                            new BigDecimal("42.00"), new BigDecimal("42.00"),
                            340, 912, null,
                            "补血安神，气血不足者宜",
                            "桂圆肉、和田大枣、宁夏枸杞，三味配方。",
                            categoryMap.get("养生茶饮")),

                    // 食疗食材类
                    createProduct("四物汤药膳包", null, "补血,女性",
                            new BigDecimal("68.00"), new BigDecimal("68.00"),
                            230, 856, null,
                            "补血调经，适合女性月经后调理",
                            "当归、川芎、白芍、熟地，经典四物配方，文火慢炖 40 分钟。",
                            categoryMap.get("食疗食材类")),

                    createProduct("五黑五谷粉", null, "脾胃,营养",
                            new BigDecimal("58.00"), new BigDecimal("58.00"),
                            680, 2103, null,
                            "健脾养胃、补肾乌发",
                            "黑米、黑豆、黑芝麻、黑枣、黑桑椹，五种黑色食材精磨。",
                            categoryMap.get("食疗食材类")),

                    // 健康调理类
                    createProduct("艾草足浴包（30包）", null, "驱寒,安神",
                            new BigDecimal("45.00"), new BigDecimal("45.00"),
                            980, 3210, null,
                            "温经散寒、舒缓疲劳，睡前泡脚 15 分钟",
                            "纯艾草、生姜、红花，棉布袋包装，开水冲泡 5 分钟后兑入温水。",
                            categoryMap.get("健康调理类")),

                    createProduct("传统艾灸盒", null, "温灸,穴位",
                            new BigDecimal("128.00"), new BigDecimal("128.00"),
                            120, 567, null,
                            "温经通络、扶阳固本",
                            "桃木艾灸盒，配 10 根纯艾条，附穴位图。",
                            categoryMap.get("健康调理类")),

                    // 女性养生专区
                    createProduct("红糖姜茶（暖宫）", null, "暖宫,经期",
                            new BigDecimal("35.00"), new BigDecimal("35.00"),
                            1200, 4521, null,
                            "暖宫散寒，缓解痛经",
                            "古法熬制黑糖块 + 老姜粉，经期前 3 天饮用最佳。",
                            categoryMap.get("女性养生专区")),

                    createProduct("益母草调理颗粒", null, "调经,女性",
                            new BigDecimal("55.00"), new BigDecimal("55.00"),
                            430, 1820, null,
                            "活血调经，适合月经不调",
                            "纯天然益母草提取，独立小包装。",
                            categoryMap.get("女性养生专区")),

                    // 中药材
                    createProduct("宁夏枸杞 250g", null, "滋补,明目",
                            new BigDecimal("48.00"), new BigDecimal("48.00"),
                            2100, 6789, null,
                            "滋肝明目、补肾益精",
                            "中宁特级头茬枸杞，无熏硫无添加。",
                            categoryMap.get("中药材")),

                    createProduct("当归片 100g", null, "补血,调经",
                            new BigDecimal("38.00"), new BigDecimal("38.00"),
                            870, 2340, null,
                            "补血活血、调经止痛",
                            "甘肃岷县当归，传统刨片工艺。",
                            categoryMap.get("中药材")),

                    // 养生器具
                    createProduct("紫砂养生壶", null, "茶具",
                            new BigDecimal("198.00"), new BigDecimal("198.00"),
                            65, 432, null,
                            "宜兴紫砂，泡茶聚香",
                            "宜兴原矿紫砂，全手工拉胚，容量 280ml。",
                            categoryMap.get("养生器具")),

                    createProduct("砭石刮痧板", null, "理疗,刮痧",
                            new BigDecimal("88.00"), new BigDecimal("88.00"),
                            340, 1567, null,
                            "活血通络，肩颈保健",
                            "泗滨砭石，富含矿物元素。",
                            categoryMap.get("养生器具"))
            );

            // 保存预定义商品
            for (Product product : predefinedProducts) {
                entityManager.persist(product);
            }

            entityManager.flush();
        }
    }

    private Product createProduct(String name, String image, String tags,
                                   BigDecimal originalPrice, BigDecimal discountPrice,
                                   Integer stock, Integer soldCount,
                                   String deliveryDescription, String efficacy,
                                   String description, ProductCategory category) {
        return new Product()
                .setName(name)
                .setImage(image)
                .setTags(tags)
                .setOriginalPrice(originalPrice)
                .setDiscountPrice(discountPrice)
                .setStock(stock)
                .setSoldCount(soldCount)
                .setDeliveryDescription(deliveryDescription)
                .setEfficacy(efficacy)
                .setDescription(description)
                .setCategoryId(category.getId())
                .setStatus(1);
    }
}
