package cn.ppsnav.product.service.impl;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.OrderLogisticsDetailMapper;
import cn.ppsnav.product.mapper.OrderLogisticsMapper;
import cn.ppsnav.product.model.dto.LogisticsEventMessage;
import cn.ppsnav.product.model.dto.OrderEventMessage;
import cn.ppsnav.product.model.dto.ShipOrderDTO;
import cn.ppsnav.product.model.dto.UpdateLogisticsDTO;
import cn.ppsnav.product.model.entity.Order;
import cn.ppsnav.product.model.entity.OrderLogistics;
import cn.ppsnav.product.model.entity.OrderLogisticsDetail;
import cn.ppsnav.product.model.vo.OrderLogisticsDetailVO;
import cn.ppsnav.product.model.vo.OrderLogisticsVO;
import cn.ppsnav.product.mq.producer.OrderLogisticsProducer;
import cn.ppsnav.product.service.OrderLogisticsService;
import cn.ppsnav.product.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 物流业务实现类
 */
@Slf4j
@Service
public class OrderLogisticsServiceImpl extends ServiceImpl<OrderLogisticsMapper, OrderLogistics> implements OrderLogisticsService {

    private final OrderService orderService;
    private final OrderLogisticsDetailMapper logisticsDetailMapper;
    private final OrderLogisticsProducer orderLogisticsProducer; // ← 新增: MQ 生产者

    public OrderLogisticsServiceImpl(
            OrderService orderService,
            OrderLogisticsDetailMapper logisticsDetailMapper,
            OrderLogisticsProducer orderLogisticsProducer) { // ← 新增参数
        this.orderService = orderService;
        this.logisticsDetailMapper = logisticsDetailMapper;
        this.orderLogisticsProducer = orderLogisticsProducer; // ← 赋值
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderLogisticsVO shipOrder(Long orderId, Long adminId, ShipOrderDTO dto) {
        log.info("管理员发货，订单ID：{}，管理员ID：{}", orderId, adminId);

        // 1. 验证订单是否存在且已付款
        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException(400, "只有已付款的订单可以发货");
        }

        // 2. 检查是否已有物流记录
        OrderLogistics existing = lambdaQuery()
                .eq(OrderLogistics::getOrderId, orderId)
                .isNull(OrderLogistics::getDeletedAt)
                .one();
        
        if (existing != null) {
            // 如果已有物流记录且状态为待发货（0），则更新它
            if (existing.getStatus() == 0) {
                log.info("订单已有待发货物流记录，更新物流信息");
                boolean updated = lambdaUpdate()
                        .eq(OrderLogistics::getId, existing.getId())
                        .set(OrderLogistics::getTrackingNo, dto.getTrackingNo())
                        .set(OrderLogistics::getLogisticsCompany, dto.getLogisticsCompany())
                        .set(OrderLogistics::getStatus, 1) // 已发货
                        .set(OrderLogistics::getRemark, dto.getRemark())
                        .set(OrderLogistics::getOperatorId, adminId)
                        .update();
                
                if (!updated) {
                    throw new BusinessException(500, "更新物流信息失败");
                }
                
                // 添加发货轨迹
                OrderLogisticsDetail detail = new OrderLogisticsDetail()
                        .setLogisticsId(existing.getId())
                        .setTime(LocalDateTime.now())
                        .setLocation("发货地")
                        .setDescription("商家已发货");
                logisticsDetailMapper.insert(detail);
                
                // 更新订单状态为已发货
                orderService.lambdaUpdate()
                        .eq(Order::getId, orderId)
                        .set(Order::getStatus, 2) // 已发货
                        .set(Order::getDeliveryTime, LocalDateTime.now())
                        .set(Order::getTrackingNo, dto.getTrackingNo())
                        .set(Order::getLogisticsCompany, dto.getLogisticsCompany())
                        .update();
                
                // 发送 MQ 消息：订单发货事件
                try {
                    OrderEventMessage shipMessage = new OrderEventMessage()
                            .setOrderNo(order.getOrderNo())
                            .setOrderId(orderId)
                            .setUserId(order.getUserId())
                            .setStatus(2); // 已发货
                    orderLogisticsProducer.sendOrderShipEvent(shipMessage);
                    log.info("已发送订单发货 MQ 消息，订单号：{}", order.getOrderNo());
                } catch (Exception e) {
                    log.error("发送 MQ 消息失败，但不影响发货流程，订单号：{}", order.getOrderNo(), e);
                }
                
                log.info("发货成功，物流ID：{}", existing.getId());
                return buildLogisticsVO(getById(existing.getId()));
            } else {
                throw new BusinessException(400, "该订单已发货");
            }
        }

        // 3. 创建新的物流记录
        OrderLogistics logistics = new OrderLogistics()
                .setOrderId(orderId)
                .setTrackingNo(dto.getTrackingNo())
                .setLogisticsCompany(dto.getLogisticsCompany())
                .setStatus(1) // 已发货
                .setRemark(dto.getRemark())
                .setOperatorId(adminId);

        save(logistics);

        // 4. 添加第一条物流轨迹
        OrderLogisticsDetail detail = new OrderLogisticsDetail()
                .setLogisticsId(logistics.getId())
                .setTime(LocalDateTime.now())
                .setLocation("发货地")
                .setDescription("商家已发货");
        logisticsDetailMapper.insert(detail);

        // 5. 更新订单状态为已发货
        orderService.lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 2) // 已发货
                .set(Order::getDeliveryTime, LocalDateTime.now())
                .set(Order::getTrackingNo, dto.getTrackingNo())
                .set(Order::getLogisticsCompany, dto.getLogisticsCompany())
                .update();

        // 6. 发送 MQ 消息：订单发货事件
        try {
            OrderEventMessage shipMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo())
                    .setOrderId(orderId)
                    .setUserId(order.getUserId())
                    .setStatus(2); // 已发货
            orderLogisticsProducer.sendOrderShipEvent(shipMessage);
            log.info("已发送订单发货 MQ 消息，订单号：{}", order.getOrderNo());
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，但不影响发货流程，订单号：{}", order.getOrderNo(), e);
        }

        log.info("发货成功，物流ID：{}", logistics.getId());
        return buildLogisticsVO(logistics);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderLogisticsVO updateLogistics(Long logisticsId, Long adminId, UpdateLogisticsDTO dto) {
        log.info("更新物流轨迹，物流ID：{}，管理员ID：{}", logisticsId, adminId);

        // 1. 查询物流记录
        OrderLogistics logistics = getById(logisticsId);
        if (logistics == null || logistics.getDeletedAt() != null) {
            throw new BusinessException(404, "物流记录不存在");
        }

        // 2. 更新物流状态和位置
        boolean updated = lambdaUpdate()
                .eq(OrderLogistics::getId, logisticsId)
                .set(OrderLogistics::getStatus, dto.getStatus())
                .set(OrderLogistics::getCurrentLocation, dto.getCurrentLocation())
                .set(OrderLogistics::getOperatorId, adminId)
                .update();

        if (!updated) {
            throw new BusinessException(500, "更新失败");
        }

        // 3. 添加物流轨迹详情
        OrderLogisticsDetail detail = new OrderLogisticsDetail()
                .setLogisticsId(logisticsId)
                .setTime(dto.getTime() != null ? dto.getTime() : LocalDateTime.now())
                .setLocation(dto.getCurrentLocation() != null ? dto.getCurrentLocation() : "未知")
                .setDescription(dto.getDescription());
        logisticsDetailMapper.insert(detail);

        // 4. 如果状态变为已签收，更新订单状态
        if (dto.getStatus() == 3) {
            orderService.lambdaUpdate()
                    .eq(Order::getId, logistics.getOrderId())
                    .set(Order::getStatus, 3) // 已完成
                    .set(Order::getFinishTime, LocalDateTime.now())
                    .update();
            
            // 发送 MQ 消息：物流签收事件
            try {
                LogisticsEventMessage signedMessage = new LogisticsEventMessage()
                        .setLogisticsId(logisticsId)
                        .setOrderId(logistics.getOrderId())
                        .setTrackingNo(logistics.getTrackingNo())
                        .setLogisticsCompany(logistics.getLogisticsCompany())
                        .setStatus(3) // 已签收
                        .setCurrentLocation(dto.getCurrentLocation());
                orderLogisticsProducer.sendLogisticsSignedEvent(signedMessage);
                log.info("已发送物流签收 MQ 消息，物流单号：{}", logistics.getTrackingNo());
            } catch (Exception e) {
                log.error("发送 MQ 消息失败，但不影响签收流程，物流单号：{}", logistics.getTrackingNo(), e);
            }
        } else {
            // 发送 MQ 消息：物流更新事件
            try {
                LogisticsEventMessage updateMessage = new LogisticsEventMessage()
                        .setLogisticsId(logisticsId)
                        .setOrderId(logistics.getOrderId())
                        .setTrackingNo(logistics.getTrackingNo())
                        .setLogisticsCompany(logistics.getLogisticsCompany())
                        .setStatus(dto.getStatus())
                        .setCurrentLocation(dto.getCurrentLocation());
                orderLogisticsProducer.sendLogisticsUpdateEvent(updateMessage);
                log.info("已发送物流更新 MQ 消息，物流单号：{}", logistics.getTrackingNo());
            } catch (Exception e) {
                log.error("发送 MQ 消息失败，但不影响物流更新流程，物流单号：{}", logistics.getTrackingNo(), e);
            }
        }

        log.info("物流轨迹更新成功");
        return buildLogisticsVO(getById(logisticsId));
    }

    @Override
    public OrderLogisticsVO getOrderLogistics(Long orderId) {
        log.info("查询订单物流信息，订单ID：{}", orderId);

        OrderLogistics logistics = lambdaQuery()
                .eq(OrderLogistics::getOrderId, orderId)
                .isNull(OrderLogistics::getDeletedAt)
                .one();

        if (logistics == null) {
            throw new BusinessException(404, "物流信息不存在");
        }

        return buildLogisticsVO(logistics);
    }

    @Override
    public OrderLogisticsVO getLogisticsByTrackingNo(String trackingNo) {
        log.info("根据物流单号查询物流信息，物流单号：{}", trackingNo);

        OrderLogistics logistics = lambdaQuery()
                .eq(OrderLogistics::getTrackingNo, trackingNo)
                .isNull(OrderLogistics::getDeletedAt)
                .one();

        if (logistics == null) {
            throw new BusinessException(404, "物流信息不存在");
        }

        return buildLogisticsVO(logistics);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long orderId, Long userId) {
        log.info("用户确认收货，订单ID：{}，用户ID：{}", orderId, userId);

        // 1. 验证订单归属
        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此订单");
        }

        // 2. 只有已发货的订单可以确认收货
        if (order.getStatus() != 2) {
            throw new BusinessException(400, "只有已发货的订单可以确认收货");
        }

        // 3. 更新订单状态
        orderService.lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 3) // 已完成
                .set(Order::getFinishTime, LocalDateTime.now())
                .update();

        // 4. 更新物流状态
        lambdaUpdate()
                .eq(OrderLogistics::getOrderId, orderId)
                .set(OrderLogistics::getStatus, 3) // 已签收
                .update();

        log.info("确认收货成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderLogisticsVO createInitialLogistics(Long orderId) {
        log.info("创建初始物流记录，订单ID：{}", orderId);

        // 1. 验证订单是否存在且已付款
        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException(400, "只有已付款的订单可以创建物流记录");
        }

        // 2. 检查是否已有物流记录
        OrderLogistics existing = lambdaQuery()
                .eq(OrderLogistics::getOrderId, orderId)
                .isNull(OrderLogistics::getDeletedAt)
                .one();
        
        if (existing != null) {
            log.info("订单已有物流记录，返回现有记录");
            return buildLogisticsVO(existing);
        }

        // 3. 创建待发货状态的物流记录
        OrderLogistics logistics = new OrderLogistics()
                .setOrderId(orderId)
                .setTrackingNo("PENDING") // 待分配
                .setLogisticsCompany("待分配")
                .setStatus(0) // 待发货
                .setRemark("订单已支付，等待商家发货")
                .setOperatorId(0L); // 系统自动创建

        save(logistics);

        // 4. 添加初始轨迹
        OrderLogisticsDetail detail = new OrderLogisticsDetail()
                .setLogisticsId(logistics.getId())
                .setTime(LocalDateTime.now())
                .setLocation("平台仓库")
                .setDescription("订单已支付，等待商家发货");
        logisticsDetailMapper.insert(detail);

        log.info("初始物流记录创建成功，物流ID：{}", logistics.getId());
        return buildLogisticsVO(logistics);
    }

    /**
     * 构建物流VO，包含轨迹详情列表
     */
    private OrderLogisticsVO buildLogisticsVO(OrderLogistics logistics) {
        OrderLogisticsVO vo = new OrderLogisticsVO(logistics);

        // 查询物流轨迹详情（按时间倒序）
        List<OrderLogisticsDetail> details = logisticsDetailMapper.selectList(
                new LambdaQueryWrapper<OrderLogisticsDetail>()
                        .eq(OrderLogisticsDetail::getLogisticsId, logistics.getId())
                        .orderByDesc(OrderLogisticsDetail::getTime)
        );

        List<OrderLogisticsDetailVO> detailVOs = details.stream()
                .map(OrderLogisticsDetailVO::new)
                .collect(Collectors.toList());

        vo.setDetails(detailVOs);
        return vo;
    }

    @Override
    public Page<OrderLogisticsVO> listAllLogistics(Integer status, String trackingNo,
                                                    String logisticsCompany, int page, int size) {
        log.info("管理员分页查询物流列表，状态：{}，物流单号：{}，物流公司：{}", 
                status, trackingNo, logisticsCompany);

        Page<OrderLogistics> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<OrderLogistics> wrapper = new LambdaQueryWrapper<OrderLogistics>()
                .isNull(OrderLogistics::getDeletedAt)
                .orderByDesc(OrderLogistics::getCreatedAt);

        // 状态筛选
        if (status != null) {
            wrapper.eq(OrderLogistics::getStatus, status);
        }

        // 物流单号模糊搜索
        if (trackingNo != null && !trackingNo.trim().isEmpty()) {
            wrapper.like(OrderLogistics::getTrackingNo, trackingNo.trim());
        }

        // 物流公司模糊搜索
        if (logisticsCompany != null && !logisticsCompany.trim().isEmpty()) {
            wrapper.like(OrderLogistics::getLogisticsCompany, logisticsCompany.trim());
        }

        Page<OrderLogistics> result = page(pageParam, wrapper);

        // 转换为 VO（不包含轨迹详情，提高性能）
        Page<OrderLogisticsVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<OrderLogisticsVO> voList = result.getRecords().stream()
                .map(OrderLogisticsVO::new)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        log.info("查询成功，共 {} 条记录", result.getTotal());
        return voPage;
    }
}
