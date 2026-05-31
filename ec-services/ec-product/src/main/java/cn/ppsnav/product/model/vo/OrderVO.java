package cn.ppsnav.product.model.vo;

import cn.ppsnav.product.model.entity.Order;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单视图对象
 */
@Data
@Accessors(chain = true)
public class OrderVO {

    /**
     * 订单ID
     */
    private Long id;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 订单总金额
     */
    private BigDecimal totalAmount;

    /**
     * 实付金额
     */
    private BigDecimal payAmount;

    /**
     * 运费
     */
    private BigDecimal freightAmount;

    /**
     * 优惠金额
     */
    private BigDecimal discountAmount;

    /**
     * 收货人姓名
     */
    private String receiverName;

    /**
     * 收货人电话
     */
    private String receiverPhone;

    /**
     * 收货地址
     */
    private String receiverAddress;

    /**
     * 订单备注
     */
    private String remark;

    /**
     * 订单状态：0=待付款, 1=已付款, 2=已发货, 3=已完成, 4=已取消, 5=退款中, 6=已退款
     */
    private Integer status;

    /**
     * 支付方式：1=微信支付, 2=支付宝, 3=银行卡
     */
    private Integer paymentType;

    /**
     * 支付时间
     */
    private LocalDateTime paymentTime;

    /**
     * 发货时间
     */
    private LocalDateTime deliveryTime;

    /**
     * 完成时间
     */
    private LocalDateTime finishTime;

    /**
     * 取消时间
     */
    private LocalDateTime cancelTime;

    /**
     * 取消原因
     */
    private String cancelReason;

    /**
     * 物流单号
     */
    private String trackingNo;

    /**
     * 物流公司
     */
    private String logisticsCompany;

    /**
     * 订单项列表
     */
    private List<OrderItemVO> items;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    public OrderVO() {
    }

    public OrderVO(Order order) {
        this.id = order.getId();
        this.orderNo = order.getOrderNo();
        this.userId = order.getUserId();
        this.totalAmount = order.getTotalAmount();
        this.payAmount = order.getPayAmount();
        this.freightAmount = order.getFreightAmount();
        this.discountAmount = order.getDiscountAmount();
        this.receiverName = order.getReceiverName();
        this.receiverPhone = order.getReceiverPhone();
        this.receiverAddress = order.getReceiverAddress();
        this.remark = order.getRemark();
        this.status = order.getStatus();
        this.paymentType = order.getPaymentType();
        this.paymentTime = order.getPaymentTime();
        this.deliveryTime = order.getDeliveryTime();
        this.finishTime = order.getFinishTime();
        this.cancelTime = order.getCancelTime();
        this.cancelReason = order.getCancelReason();
        this.trackingNo = order.getTrackingNo();
        this.logisticsCompany = order.getLogisticsCompany();
        this.createdAt = order.getCreatedAt();
        this.updatedAt = order.getUpdatedAt();
    }
}
