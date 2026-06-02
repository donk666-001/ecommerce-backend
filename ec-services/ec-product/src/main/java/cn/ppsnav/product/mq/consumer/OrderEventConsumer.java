package cn.ppsnav.product.mq.consumer;

import cn.ppsnav.product.config.RocketMQConfig;
import cn.ppsnav.product.mapper.OrderMapper;
import cn.ppsnav.product.model.dto.OrderEventMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 订单事件消费者
 * 监听订单相关事件并处理业务逻辑
 * 
 * 工作原理:
 * - RocketMQ 客户端在应用启动时与 NameServer 建立连接
 * - @RocketMQMessageListener 注解的方法会被注册为消息监听器
 * - RocketMQ Broker 主动推送消息到监听器,无需轮询
 * - 消息处理是异步的,不阻塞主线程
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final OrderMapper orderMapper;

    /**
     * 监听订单创建事件
     * 业务场景:
     * - 发送订单创建通知给用户
     * - 预留库存(防止超卖)
     * - 记录审计日志
     * - 触发风控检查
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.ORDER_TOPIC,
        consumerGroup = RocketMQConfig.ORDER_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.ORDER_CREATE_TAG
    )
    public class OrderCreateListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                OrderEventMessage event = objectMapper.readValue(message, OrderEventMessage.class);
                log.info("✅ 收到订单创建事件 - 订单号: {}, 用户ID: {}, 金额: {}", 
                        event.getOrderNo(), event.getUserId(), event.getTotalAmount());
                
                // TODO: 实际业务逻辑
                // 1. 发送通知
                // notificationService.sendOrderCreatedNotification(event.getUserId(), event.getOrderNo());
                
                // 2. 预留库存
                // inventoryService.reserveStock(event.getOrderId());
                
                // 3. 记录审计日志
                // auditLogService.logOrderCreate(event);
                
                log.info("订单创建事件处理完成 - 订单号: {}", event.getOrderNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析订单创建消息失败: {}", message, e);
                // 注意: 这里不抛异常,避免消息重复消费
            } catch (Exception e) {
                log.error("❌ 处理订单创建事件失败", e);
                // 抛出异常会触发重试机制
                throw e;
            }
        }
    }

    /**
     * 监听订单支付事件
     * 业务场景:
     * - 触发发货流程(自动发货商品)
     * - 发送支付成功通知
     * - 更新用户积分
     * - 生成发票
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.ORDER_TOPIC,
        consumerGroup = RocketMQConfig.ORDER_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.ORDER_PAY_TAG
    )
    public class OrderPayListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                OrderEventMessage event = objectMapper.readValue(message, OrderEventMessage.class);
                log.info("✅ 收到订单支付事件 - 订单号: {}, 支付金额: {}", 
                        event.getOrderNo(), event.getPayAmount());
                
                // TODO: 实际业务逻辑
                // 1. 发送支付成功通知
                // notificationService.sendPaymentSuccessNotification(event.getUserId(), event.getOrderNo());
                
                // 2. 增加用户积分
                // userService.addPoints(event.getUserId(), calculatePoints(event.getPayAmount()));
                
                // 3. 自动生成发票(如果需要)
                // invoiceService.generateInvoice(event.getOrderId());
                
                // 4. 对于虚拟商品,自动发货
                // if (isVirtualProduct(event.getOrderId())) {
                //     deliveryService.autoDeliver(event.getOrderId());
                // }
                
                log.info("订单支付事件处理完成 - 订单号: {}", event.getOrderNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析订单支付消息失败: {}", message, e);
            } catch (Exception e) {
                log.error("❌ 处理订单支付事件失败", e);
                throw e;
            }
        }
    }

    /**
     * 监听订单发货事件
     * 业务场景:
     * - 发送发货通知给用户
     * - 开始物流追踪
     * - 更新预计送达时间
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.ORDER_TOPIC,
        consumerGroup = RocketMQConfig.ORDER_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.ORDER_SHIP_TAG
    )
    public class OrderShipListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                OrderEventMessage event = objectMapper.readValue(message, OrderEventMessage.class);
                log.info("✅ 收到订单发货事件 - 订单号: {}", event.getOrderNo());
                
                // TODO: 实际业务逻辑
                // 1. 发送发货通知
                // notificationService.sendShipmentNotification(event.getUserId(), event.getOrderNo());
                
                // 2. 开始物流追踪
                // logisticsTrackingService.startTracking(event.getOrderId());
                
                // 3. 更新预计送达时间
                // orderService.updateEstimatedDeliveryTime(event.getOrderId());
                
                log.info("订单发货事件处理完成 - 订单号: {}", event.getOrderNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析订单发货消息失败: {}", message, e);
            } catch (Exception e) {
                log.error("❌ 处理订单发货事件失败", e);
                throw e;
            }
        }
    }

    /**
     * 监听订单完成事件
     * 业务场景:
     * - 增加用户积分
     * - 发送评价邀请
     * - 清理购物车中的相关商品
     * - 触发推荐算法更新
     */
    @RocketMQMessageListener(
        topic = RocketMQConfig.ORDER_TOPIC,
        consumerGroup = RocketMQConfig.ORDER_CONSUMER_GROUP,
        selectorExpression = RocketMQConfig.ORDER_COMPLETE_TAG
    )
    public class OrderCompleteListener implements RocketMQListener<String> {
        @Override
        public void onMessage(String message) {
            try {
                OrderEventMessage event = objectMapper.readValue(message, OrderEventMessage.class);
                log.info("✅ 收到订单完成事件 - 订单号: {}", event.getOrderNo());
                
                // TODO: 实际业务逻辑
                // 1. 增加用户积分
                // userService.addPoints(event.getUserId(), calculateCompletionPoints(event.getPayAmount()));
                
                // 2. 发送评价邀请
                // notificationService.sendReviewInvitation(event.getUserId(), event.getOrderNo());
                
                // 3. 清理购物车
                // cartService.removePurchasedItems(event.getUserId(), event.getOrderId());
                
                // 4. 更新用户购买历史,用于推荐算法
                // recommendationService.updateUserPreference(event.getUserId(), event.getOrderId());
                
                log.info("订单完成事件处理完成 - 订单号: {}", event.getOrderNo());
                
            } catch (JsonProcessingException e) {
                log.error("❌ 解析订单完成消息失败: {}", message, e);
            } catch (Exception e) {
                log.error("❌ 处理订单完成事件失败", e);
                throw e;
            }
        }
    }
}
