package cn.ppsnav.common.mybatis.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 字段自动填充处理器
 * 负责在 INSERT / UPDATE 时自动写入 createdAt 和 updatedAt
 * 通过 MyBatisPlusConfig 的 @Bean 注册，无需 @Component
 */
public class AutoFillMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入时自动填充：createdAt 和 updatedAt 均设为当前时间
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
    }

    /**
     * 更新时自动填充：updatedAt 更新为当前时间
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
