package cn.ppsnav.product.service;

import cn.ppsnav.product.model.dto.RefundApplyDTO;
import cn.ppsnav.product.model.dto.RefundAuditDTO;
import cn.ppsnav.product.model.entity.OrderRefund;
import cn.ppsnav.product.model.vo.OrderRefundVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 退款业务接口
 */
public interface OrderRefundService extends IService<OrderRefund> {

    /**
     * 申请退款（用户操作）
     *
     * @param orderId 订单ID
     * @param userId  用户ID
     * @param dto     退款信息
     * @return 退款信息
     */
    OrderRefundVO applyRefund(Long orderId, Long userId, RefundApplyDTO dto);

    /**
     * 审核退款（管理员操作）
     *
     * @param refundId 退款ID
     * @param adminId  管理员ID
     * @param dto      审核信息
     */
    void auditRefund(Long refundId, Long adminId, RefundAuditDTO dto);

    /**
     * 查询退款详情
     *
     * @param refundId 退款ID
     * @return 退款信息
     */
    OrderRefundVO getRefundDetail(Long refundId);

    /**
     * 根据退款单号查询退款
     *
     * @param refundNo 退款单号
     * @return 退款信息
     */
    OrderRefundVO getRefundByRefundNo(String refundNo);

    /**
     * 分页查询用户的退款列表
     *
     * @param userId 用户ID
     * @param status 状态筛选（null=全部）
     * @param page   页码
     * @param size   每页条数
     * @return 分页退款列表
     */
    Page<OrderRefundVO> listUserRefunds(Long userId, Integer status, int page, int size);

    /**
     * 分页查询所有退款列表（管理员）
     *
     * @param status 状态筛选（null=全部）
     * @param page   页码
     * @param size   每页条数
     * @return 分页退款列表
     */
    Page<OrderRefundVO> listAllRefunds(Integer status, int page, int size);

    /**
     * 取消退款申请（用户操作）
     *
     * @param refundId 退款ID
     * @param userId   用户ID
     */
    void cancelRefund(Long refundId, Long userId);
}
