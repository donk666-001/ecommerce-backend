package cn.ppsnav.order.service;

import cn.ppsnav.order.model.dto.CreateOrderDTO;
import cn.ppsnav.order.model.dto.OrderQueryDTO;
import cn.ppsnav.order.model.entity.Order;
import cn.ppsnav.order.model.vo.OrderVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 订单业务接口
 */
public interface OrderService extends IService<Order> {

    /**
     * 创建订单（从购物车结算）
     *
     * @param userId 用户ID
     * @param dto    订单信息
     * @return 订单VO
     */
    OrderVO createOrder(Long userId, CreateOrderDTO dto);

    /**
     * 查询订单详情
     *
     * @param userId 用户ID
     * @param orderId 订单ID
     * @return 订单VO
     */
    OrderVO getOrderDetail(Long userId, Long orderId);

    /**
     * 根据订单号查询订单
     *
     * @param userId  用户ID
     * @param orderNo 订单号
     * @return 订单VO
     */
    OrderVO getOrderByOrderNo(Long userId, String orderNo);

    /**
     * 分页查询订单列表
     *
     * @param userId 用户ID
     * @param query  查询条件
     * @return 分页订单列表
     */
    Page<OrderVO> listOrders(Long userId, OrderQueryDTO query);

    /**
     * 取消订单
     *
     * @param userId  用户ID
     * @param orderId 订单ID
     * @param reason  取消原因
     */
    void cancelOrder(Long userId, Long orderId, String reason);

    /**
     * 确认收货
     *
     * @param userId  用户ID
     * @param orderId 订单ID
     */
    void confirmReceipt(Long userId, Long orderId);

    /**
     * 删除订单（软删除）
     *
     * @param userId  用户ID
     * @param orderId 订单ID
     */
    void deleteOrder(Long userId, Long orderId);

    /**
     * 支付订单。
     *
     * @param userId      用户ID
     * @param orderId     订单ID
     * @param paymentType 支付方式
     */
    void pay(Long userId, Long orderId, Integer paymentType);

    /**
     * 模拟支付（仅用于测试）
     *
     * @param userId  用户ID
     * @param orderId 订单ID
     */
    void mockPay(Long userId, Long orderId);

    /**
     * 标记订单已支付（支付服务回调调用）
     *
     * @param orderNo 订单号
     * @param alipayTradeNo 支付宝交易号
     * @param paymentType 支付方式
     */
    OrderVO markPaid(String orderNo, String alipayTradeNo, Integer paymentType);
}

