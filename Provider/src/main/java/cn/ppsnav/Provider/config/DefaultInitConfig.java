package cn.ppsnav.Provider.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 默认数据库表数据初始化配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "default-data")
public class DefaultInitConfig {
    private InitEnabled initEnabled;

    @Data
    public static class InitEnabled {
        /**
         * 角色表初始化
         */
        private Boolean role;
    }
}
