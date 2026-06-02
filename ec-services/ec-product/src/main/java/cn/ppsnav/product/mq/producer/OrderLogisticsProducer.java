package cn.ppsnav.product.mq.producer;

import cn.ppsnav.product.config.RabbitMQConfig;
import cn.ppsnav.product.model.dto.LogisticsEventMessage;
import cn.ppsnav.product.model.dto.OrderEventMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 订单和物流事件生产者
 * 负责发送订单状态变更和物流追踪更新消息到 RabbitMQ
 */
@Slf4j
@Component
public class OrderLogisticsProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 构造函数，注入 Spring Boot 自动配置的 ObjectMapper（已包含 JSR310 模块支持）
     */
    public OrderLogisticsProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送订单创建事件
     */
    public void sendOrderCreateEvent(OrderEventMessage message) {
        message.setEventType("create")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.ORDER_EXCHANGE, 
                   RabbitMQConfig.ORDER_CREATE_ROUTING_KEY, 
                   message);
    }

    /**
     * 发送订单支付事件
     */
    public void sendOrderPayEvent(OrderEventMessage message) {
        message.setEventType("pay")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.ORDER_EXCHANGE, 
                   RabbitMQConfig.ORDER_PAY_ROUTING_KEY, 
                   message);
    }

    /**
     * 发送订单发货事件
     */
    public void sendOrderShipEvent(OrderEventMessage message) {
        message.setEventType("ship")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.ORDER_EXCHANGE, 
                   RabbitMQConfig.ORDER_SHIP_ROUTING_KEY, 
                   message);
    }

    /**
     * 发送订单完成事件
     */
    public void sendOrderCompleteEvent(OrderEventMessage message) {
        message.setEventType("complete")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.ORDER_EXCHANGE, 
                   RabbitMQConfig.ORDER_COMPLETE_ROUTING_KEY, 
                   message);
    }

    /**
     * 发送物流更新事件
     */
    public void sendLogisticsUpdateEvent(LogisticsEventMessage message) {
        message.setEventType("update")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.LOGISTICS_EXCHANGE, 
                   RabbitMQConfig.LOGISTICS_UPDATE_ROUTING_KEY, 
                   message);
    }

    /**
     * 发送物流签收事件
     */
    public void sendLogisticsSignedEvent(LogisticsEventMessage message) {
        message.setEventType("signed")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RabbitMQConfig.LOGISTICS_EXCHANGE, 
                   RabbitMQConfig.LOGISTICS_SIGNED_ROUTING_KEY, 
                   message);
    }

    /**
     * 通用消息发送方法
     */
    private void sendMessage(String exchange, String routingKey, Object message) {
        try {
            String jsonMessage = objectMapper.writeValueAsString(message);
            rabbitTemplate.convertAndSend(exchange, routingKey, jsonMessage);
            log.info("发送 MQ 消息成功 - 交换机: {}, 路由键: {}, 消息: {}", 
                    exchange, routingKey, jsonMessage);
        } catch (JsonProcessingException e) {
            log.error("序列化 MQ 消息失败", e);
            throw new RuntimeException("序列化消息失败", e);
        }
    }
}
