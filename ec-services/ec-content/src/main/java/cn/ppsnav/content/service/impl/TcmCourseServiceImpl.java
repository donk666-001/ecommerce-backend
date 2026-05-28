package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.TcmCourseMapper;
import cn.ppsnav.content.model.entity.TcmCourse;
import cn.ppsnav.content.model.vo.TcmCourseVO;
import cn.ppsnav.content.service.TcmCourseService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TcmCourseServiceImpl implements TcmCourseService {

    private final TcmCourseMapper tcmCourseMapper;

    @Override
    public List<TcmCourseVO> listForUserProfile(Long userId) {
        return tcmCourseMapper.selectList(new LambdaQueryWrapper<TcmCourse>()
                        .eq(TcmCourse::getStatus, 1)
                        .orderByDesc(TcmCourse::getCreatedAt)
                        .last("LIMIT 20"))
                .stream()
                .map(TcmCourseVO::from)
                .toList();
    }
}
