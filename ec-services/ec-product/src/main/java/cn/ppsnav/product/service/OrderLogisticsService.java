package cn.ppsnav.product.service;

import cn.ppsnav.product.model.dto.ShipOrderDTO;
import cn.ppsnav.product.model.dto.UpdateLogisticsDTO;
import cn.ppsnav.product.model.entity.OrderLogistics;
import cn.ppsnav.product.model.vo.OrderLogisticsVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 物流业务接口
 */
public interface OrderLogisticsService extends IService<OrderLogistics> {

    /**
     * 发货（管理员操作）
     *
     * @param orderId   订单ID
     * @param adminId   管理员ID
     * @param dto       发货信息
     * @return 物流信息
     */
    OrderLogisticsVO shipOrder(Long orderId, Long adminId, ShipOrderDTO dto);

    /**
     * 更新物流轨迹（管理员操作）
     *
     * @param logisticsId 物流ID
     * @param adminId     管理员ID
     * @param dto         轨迹信息
     * @return 物流信息
     */
    OrderLogisticsVO updateLogistics(Long logisticsId, Long adminId, UpdateLogisticsDTO dto);

    /**
     * 查询订单物流信息
     *
     * @param orderId 订单ID
     * @return 物流信息
     */
    OrderLogisticsVO getOrderLogistics(Long orderId);

    /**
     * 根据物流单号查询物流信息
     *
     * @param trackingNo 物流单号
     * @return 物流信息
     */
    OrderLogisticsVO getLogisticsByTrackingNo(String trackingNo);

    /**
     * 确认签收（用户操作）
     *
     * @param orderId 订单ID
     * @param userId  用户ID
     */
    void confirmReceipt(Long orderId, Long userId);

    /**
     * 创建初始物流记录（支付后自动调用）
     *
     * @param orderId 订单ID
     * @return 物流信息
     */
    OrderLogisticsVO createInitialLogistics(Long orderId);

    /**
     * 分页查询所有物流列表（管理员）
     *
     * @param status          物流状态筛选（null=全部）
     * @param trackingNo      物流单号模糊搜索（null=不筛选）
     * @param logisticsCompany 物流公司模糊搜索（null=不筛选）
     * @param page            页码
     * @param size            每页条数
     * @return 分页物流列表
     */
    Page<OrderLogisticsVO> listAllLogistics(Integer status, String trackingNo, 
                                            String logisticsCompany, int page, int size);
}
