package cn.ppsnav.common.mybatis.config;

import cn.ppsnav.common.mybatis.handler.AutoFillMetaObjectHandler;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 公共配置：分页插件 + 字段自动填充
 */
@Configuration
@MapperScan("cn.ppsnav.**.mapper")
public class MyBatisPlusConfig {

    /**
     * 分页插件，支持 MySQL 方言
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

    /**
     * 字段自动填充处理器，负责 INSERT/UPDATE 时写入 createdAt 和 updatedAt
     * 注册为 @Bean 而非依赖 @ComponentScan，保证所有引用此模块的服务都能生效
     */
    @Bean
    public AutoFillMetaObjectHandler autoFillMetaObjectHandler() {
        return new AutoFillMetaObjectHandler();
    }
}