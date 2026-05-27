package cn.ppsnav.expert.service;

import cn.ppsnav.expert.model.dto.AdminReviewRequest;
import cn.ppsnav.expert.model.dto.SubmitApplicationRequest;
import cn.ppsnav.expert.model.vo.AdminApplicationVO;
import cn.ppsnav.expert.model.vo.MyApplicationVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import cn.ppsnav.expert.model.entity.ExpertApplication;
import org.springframework.web.multipart.MultipartFile;

/**
 * 专家认证申请 Service 接口
 */
public interface ExpertApplicationService extends IService<ExpertApplication> {

    /** 上传认证附件到 MinIO，返回 objectKey */
    String uploadAttachment(MultipartFile file, Long userId);

    /** 提交认证申请，返回申请状态 VO */
    MyApplicationVO submitApplication(Long userId, SubmitApplicationRequest req);

    /** 查询当前用户最新一条申请（无申请返回 null） */
    MyApplicationVO getMyApplication(Long userId);

    /** 撤回申请（仅 SUBMITTED/REVIEWING 可撤回） */
    void withdrawApplication(Long userId, Long appId);

    /** 管理员分页列表（status 为 null 时默认返回 SUBMITTED+REVIEWING） */
    Page<AdminApplicationVO> listApplicationsForAdmin(String status, int page, int size);

    /** 管理员查看申请详情（含手机号，Feign 查 ec-user） */
    AdminApplicationVO getApplicationForAdmin(Long appId);

    /** 管理员审核：APPROVE（通过）或 REJECT（驳回） */
    void reviewApplication(Long adminId, Long appId, AdminReviewRequest req);
}
