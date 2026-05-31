package cn.ppsnav.product.config;

import java.security.Principal;

/**
 * 商品客服 STOMP Principal 实现
 */
public class ProductCsPrincipal implements Principal {
    
    private final String name;

    public ProductCsPrincipal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }
}
