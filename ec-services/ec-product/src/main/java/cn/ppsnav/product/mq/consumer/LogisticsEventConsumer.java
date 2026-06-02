package cn.ppsnav.product.mq.consumer;

import cn.ppsnav.product.config.RocketMQConfig;
import cn.ppsnav.product.model.dto.LogisticsEventMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 物流事件消费者
 * 监听物流追踪相关事件并处理业务逻辑
 * 
 * 工作原理:
 * - RocketMQ 客户端在应用启动时与 NameServer 建立连接
 * - @RocketMQMessageListener 注解的方法会被注册为消息监听器
 * - RocketMQ Broker 主动推送消息到监听器,无需轮询
 * - 消息处理是异步的,不影响主业务流程
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogisticsEventConsumer {

    private final ObjectMapper objectMapper;

    /**
     * 监听物流更新事件
     * 业务场景:
     * - 更新物流轨迹到数据库
     * - 推送实时位置给用户(通过 WebSocket)
     * - 记录物流历史
     * - 触发异常检测(如长时间未更新)
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.LOGISTICS_TOPIC,
        consumerGroup = RocketMQConfig.LOGISTICS_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.LOGISTICS_UPDATE_TAG
    )
    public class LogisticsUpdateListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                LogisticsEventMessage event = objectMapper.readValue(message, LogisticsEventMessage.class);
                log.info("✅ 收到物流更新事件 - 订单号: {}, 物流单号: {}, 当前位置: {}", 
                        event.getOrderNo(), event.getTrackingNo(), event.getCurrentLocation());
                
                // TODO: 实际业务逻辑
                // 1. 更新物流轨迹到数据库
                // logisticsDetailService.addTrackingDetail(event);
                
                // 2. 推送实时位置给用户(通过 WebSocket)
                // webSocketService.pushLogisticsUpdate(event.getUserId(), event);
                
                // 3. 记录物流历史
                // logisticsHistoryService.recordUpdate(event);
                
                // 4. 异常检测
                // if (isAbnormalDelay(event)) {
                //     alertService.sendLogisticsDelayAlert(event);
                // }
                
                log.info("物流更新事件处理完成 - 物流单号: {}", event.getTrackingNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析物流更新消息失败: {}", message, e);
            } catch (Exception e) {
                log.error("❌ 处理物流更新事件失败", e);
                throw e;
            }
        }
    }

    /**
     * 监听物流签收事件
     * 业务场景:
     * - 更新订单状态为已完成
     * - 发送签收通知给用户
     * - 触发评价流程
     * - 释放库存预留
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.LOGISTICS_TOPIC,
        consumerGroup = RocketMQConfig.LOGISTICS_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.LOGISTICS_SIGNED_TAG
    )
    public class LogisticsSignedListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                LogisticsEventMessage event = objectMapper.readValue(message, LogisticsEventMessage.class);
                log.info("✅ 收到物流签收事件 - 订单号: {}, 物流单号: {}", 
                        event.getOrderNo(), event.getTrackingNo());
                
                // TODO: 实际业务逻辑
                // 1. 更新订单状态为已完成
                // orderService.completeOrder(event.getOrderId());
                
                // 2. 发送签收通知
                // notificationService.sendDeliveryConfirmation(event.getUserId(), event.getOrderNo());
                
                // 3. 触发评价流程
                // reviewService.initiateReviewProcess(event.getOrderId());
                
                // 4. 释放库存预留
                // inventoryService.releaseReservedStock(event.getOrderId());
                
                // 5. 更新用户购买统计
                // userStatisticsService.updatePurchaseStats(event.getUserId());
                
                log.info("物流签收事件处理完成 - 物流单号: {}", event.getTrackingNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析物流签收消息失败: {}", message, e);
            } catch (Exception e) {
                log.error("❌ 处理物流签收事件失败", e);
                throw e;
            }
        }
    }
}
