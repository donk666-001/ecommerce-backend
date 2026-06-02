package cn.ppsnav.product.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置类
 * 定义订单和物流相关的交换机、队列和绑定关系
 */
@Configuration
public class RabbitMQConfig {

    // ==================== 交换机定义 ====================
    
    /**
     * 订单事件交换机（主题交换机）
     * 用于广播订单状态变更事件
     */
    public static final String ORDER_EXCHANGE = "order.exchange";
    
    /**
     * 物流事件交换机（主题交换机）
     * 用于广播物流状态更新事件
     */
    public static final String LOGISTICS_EXCHANGE = "logistics.exchange";

    // ==================== 队列定义 ====================
    
    /**
     * 订单创建队列
     */
    public static final String ORDER_CREATE_QUEUE = "order.create.queue";
    
    /**
     * 订单支付队列
     */
    public static final String ORDER_PAY_QUEUE = "order.pay.queue";
    
    /**
     * 订单发货队列
     */
    public static final String ORDER_SHIP_QUEUE = "order.ship.queue";
    
    /**
     * 订单完成队列
     */
    public static final String ORDER_COMPLETE_QUEUE = "order.complete.queue";
    
    /**
     * 物流更新队列
     */
    public static final String LOGISTICS_UPDATE_QUEUE = "logistics.update.queue";
    
    /**
     * 物流签收队列
     */
    public static final String LOGISTICS_SIGNED_QUEUE = "logistics.signed.queue";

    // ==================== 路由键定义 ====================
    
    /**
     * 订单创建路由键
     */
    public static final String ORDER_CREATE_ROUTING_KEY = "order.create";
    
    /**
     * 订单支付路由键
     */
    public static final String ORDER_PAY_ROUTING_KEY = "order.pay";
    
    /**
     * 订单发货路由键
     */
    public static final String ORDER_SHIP_ROUTING_KEY = "order.ship";
    
    /**
     * 订单完成路由键
     */
    public static final String ORDER_COMPLETE_ROUTING_KEY = "order.complete";
    
    /**
     * 物流更新路由键
     */
    public static final String LOGISTICS_UPDATE_ROUTING_KEY = "logistics.update";
    
    /**
     * 物流签收路由键
     */
    public static final String LOGISTICS_SIGNED_ROUTING_KEY = "logistics.signed";

    // ==================== Bean 定义 ====================

    /**
     * 订单事件交换机
     */
    @Bean
    public Exchange orderExchange() {
        return ExchangeBuilder.topicExchange(ORDER_EXCHANGE)
                .durable(true)
                .build();
    }

    /**
     * 物流事件交换机
     */
    @Bean
    public Exchange logisticsExchange() {
        return ExchangeBuilder.topicExchange(LOGISTICS_EXCHANGE)
                .durable(true)
                .build();
    }

    /**
     * 订单创建队列
     */
    @Bean
    public Queue orderCreateQueue() {
        return QueueBuilder.durable(ORDER_CREATE_QUEUE)
                .withArgument("x-message-ttl", 60000) // 消息 TTL 60秒
                .build();
    }

    /**
     * 订单支付队列
     */
    @Bean
    public Queue orderPayQueue() {
        return QueueBuilder.durable(ORDER_PAY_QUEUE).build();
    }

    /**
     * 订单发货队列
     */
    @Bean
    public Queue orderShipQueue() {
        return QueueBuilder.durable(ORDER_SHIP_QUEUE).build();
    }

    /**
     * 订单完成队列
     */
    @Bean
    public Queue orderCompleteQueue() {
        return QueueBuilder.durable(ORDER_COMPLETE_QUEUE).build();
    }

    /**
     * 物流更新队列
     */
    @Bean
    public Queue logisticsUpdateQueue() {
        return QueueBuilder.durable(LOGISTICS_UPDATE_QUEUE).build();
    }

    /**
     * 物流签收队列
     */
    @Bean
    public Queue logisticsSignedQueue() {
        return QueueBuilder.durable(LOGISTICS_SIGNED_QUEUE).build();
    }

    // ==================== 绑定关系 ====================

    /**
     * 绑定订单创建队列到订单交换机
     */
    @Bean
    public Binding orderCreateBinding() {
        return BindingBuilder.bind(orderCreateQueue())
                .to(orderExchange())
                .with(ORDER_CREATE_ROUTING_KEY)
                .noargs();
    }

    /**
     * 绑定订单支付队列到订单交换机
     */
    @Bean
    public Binding orderPayBinding() {
        return BindingBuilder.bind(orderPayQueue())
                .to(orderExchange())
                .with(ORDER_PAY_ROUTING_KEY)
                .noargs();
    }

    /**
     * 绑定订单发货队列到订单交换机
     */
    @Bean
    public Binding orderShipBinding() {
        return BindingBuilder.bind(orderShipQueue())
                .to(orderExchange())
                .with(ORDER_SHIP_ROUTING_KEY)
                .noargs();
    }

    /**
     * 绑定订单完成队列到订单交换机
     */
    @Bean
    public Binding orderCompleteBinding() {
        return BindingBuilder.bind(orderCompleteQueue())
                .to(orderExchange())
                .with(ORDER_COMPLETE_ROUTING_KEY)
                .noargs();
    }

    /**
     * 绑定物流更新队列到物流交换机
     */
    @Bean
    public Binding logisticsUpdateBinding() {
        return BindingBuilder.bind(logisticsUpdateQueue())
                .to(logisticsExchange())
                .with(LOGISTICS_UPDATE_ROUTING_KEY)
                .noargs();
    }

    /**
     * 绑定物流签收队列到物流交换机
     */
    @Bean
    public Binding logisticsSignedBinding() {
        return BindingBuilder.bind(logisticsSignedQueue())
                .to(logisticsExchange())
                .with(LOGISTICS_SIGNED_ROUTING_KEY)
                .noargs();
    }
}
