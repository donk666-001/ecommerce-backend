package cn.ppsnav.api.product.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * 商品推荐 DTO，供 AI 服务通过 Feign 调用读取。
 */
@Data
@Accessors(chain = true)
public class ProductRecommendationDTO {

    private Long id;

    private String name;

    private String image;

    private String tags;

    private BigDecimal originalPrice;

    private BigDecimal discountPrice;

    private String efficacy;

    private String description;

    private String categoryName;

    private String targetUrl;
}
