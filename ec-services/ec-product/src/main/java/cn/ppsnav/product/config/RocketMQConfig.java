package cn.ppsnav.product.config;

import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ 配置常量类
 * 定义订单和物流相关的 Topic 和 Tag
 */
@Configuration
public class RocketMQConfig {

    // ==================== Topic 定义 ====================
    
    /**
     * 订单事件 Topic
     * 用于广播订单状态变更事件
     */
    public static final String ORDER_TOPIC = "order-topic";
    
    /**
     * 物流事件 Topic
     * 用于广播物流状态更新事件
     */
    public static final String LOGISTICS_TOPIC = "logistics-topic";

    // ==================== Consumer Group 定义 ====================
    
    /**
     * 订单消费者组
     */
    public static final String ORDER_CONSUMER_GROUP = "order-consumer-group";
    
    /**
     * 物流消费者组
     */
    public static final String LOGISTICS_CONSUMER_GROUP = "logistics-consumer-group";

    // ==================== Tag 定义 ====================
    
    /**
     * 订单创建标签
     */
    public static final String ORDER_CREATE_TAG = "create";
    
    /**
     * 订单支付标签
     */
    public static final String ORDER_PAY_TAG = "pay";
    
    /**
     * 订单发货标签
     */
    public static final String ORDER_SHIP_TAG = "ship";
    
    /**
     * 订单完成标签
     */
    public static final String ORDER_COMPLETE_TAG = "complete";
    
    /**
     * 物流更新标签
     */
    public static final String LOGISTICS_UPDATE_TAG = "update";
    
    /**
     * 物流签收标签
     */
    public static final String LOGISTICS_SIGNED_TAG = "signed";

    // ==================== NameServer 地址 ====================
    
    /**
     * RocketMQ NameServer 地址
     * 通过环境变量或配置文件设置
     */
    public static final String NAME_SERVER = "${ROCKETMQ_NAME_SERVER:localhost:9876}";
}
