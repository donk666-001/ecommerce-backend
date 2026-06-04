package cn.ppsnav.api.product.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 商品基本信息（内部 Feign 调用返回）。
 */
@Data
public class ProductBasicDTO {

    private Long id;

    private String name;

    private String image;

    private BigDecimal discountPrice;

    private Integer stock;

    private Integer status;
}
