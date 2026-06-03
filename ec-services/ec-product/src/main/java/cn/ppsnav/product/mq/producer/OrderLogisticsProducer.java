package cn.ppsnav.product.mq.producer;

import cn.ppsnav.product.config.RocketMQConfig;
import cn.ppsnav.product.model.dto.LogisticsEventMessage;
import cn.ppsnav.product.model.dto.OrderEventMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 订单和物流事件生产者
 * 负责发送订单状态变更和物流追踪更新消息到 RocketMQ
 */
@Slf4j
@Component
public class OrderLogisticsProducer {

    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 构造函数，注入 Spring Boot 自动配置的 ObjectMapper（已包含 JSR310 模块支持）
     */
    public OrderLogisticsProducer(RocketMQTemplate rocketMQTemplate, ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送订单创建事件
     */
    public void sendOrderCreateEvent(OrderEventMessage message) {
        message.setEventType("create")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.ORDER_TOPIC, 
                   RocketMQConfig.ORDER_CREATE_TAG, 
                   message);
    }

    /**
     * 发送订单支付事件
     */
    public void sendOrderPayEvent(OrderEventMessage message) {
        message.setEventType("pay")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.ORDER_TOPIC, 
                   RocketMQConfig.ORDER_PAY_TAG, 
                   message);
    }

    /**
     * 发送订单发货事件
     */
    public void sendOrderShipEvent(OrderEventMessage message) {
        message.setEventType("ship")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.ORDER_TOPIC, 
                   RocketMQConfig.ORDER_SHIP_TAG, 
                   message);
    }

    /**
     * 发送订单完成事件
     */
    public void sendOrderCompleteEvent(OrderEventMessage message) {
        message.setEventType("complete")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.ORDER_TOPIC, 
                   RocketMQConfig.ORDER_COMPLETE_TAG, 
                   message);
    }

    /**
     * 发送物流更新事件
     */
    public void sendLogisticsUpdateEvent(LogisticsEventMessage message) {
        message.setEventType("update")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.LOGISTICS_TOPIC, 
                   RocketMQConfig.LOGISTICS_UPDATE_TAG, 
                   message);
    }

    /**
     * 发送物流签收事件
     */
    public void sendLogisticsSignedEvent(LogisticsEventMessage message) {
        message.setEventType("signed")
               .setEventTime(LocalDateTime.now());
        
        sendMessage(RocketMQConfig.LOGISTICS_TOPIC, 
                   RocketMQConfig.LOGISTICS_SIGNED_TAG, 
                   message);
    }

    /**
     * 通用消息发送方法
     */
    private void sendMessage(String topic, String tag, Object message) {
        try {
            String jsonMessage = objectMapper.writeValueAsString(message);
            // RocketMQ 使用 destination 格式: topic:tag
            String destination = tag != null && !tag.isEmpty() ? topic + ":" + tag : topic;
            
            rocketMQTemplate.syncSend(destination, 
                MessageBuilder.withPayload(jsonMessage).build());
            
            log.info("发送 RocketMQ 消息成功 - Topic: {}, Tag: {}, 消息: {}", 
                    topic, tag, jsonMessage);
        } catch (JsonProcessingException e) {
            log.error("序列化 RocketMQ 消息失败", e);
            throw new RuntimeException("序列化消息失败", e);
        }
    }
}
