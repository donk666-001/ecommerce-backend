package cn.ppsnav.content.service;

import cn.ppsnav.content.model.vo.TcmCourseVO;

import java.util.List;

public interface TcmCourseService {
    List<TcmCourseVO> listForUserProfile(Long userId);

    TcmCourseVO getById(Long id);
}
