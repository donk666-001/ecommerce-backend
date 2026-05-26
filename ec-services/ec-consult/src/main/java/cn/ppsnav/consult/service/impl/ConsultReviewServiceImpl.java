package cn.ppsnav.consult.service.impl;

import cn.ppsnav.consult.mapper.ConsultReviewMapper;
import cn.ppsnav.consult.model.entity.ConsultReview;
import cn.ppsnav.consult.service.ConsultReviewService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 咨询评价 Service 实现
 */
@Service
@RequiredArgsConstructor
public class ConsultReviewServiceImpl extends ServiceImpl<ConsultReviewMapper, ConsultReview>
        implements ConsultReviewService {
}
