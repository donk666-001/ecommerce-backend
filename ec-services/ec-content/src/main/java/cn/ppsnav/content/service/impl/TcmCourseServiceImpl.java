package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.TcmCourseMapper;
import cn.ppsnav.content.model.entity.TcmCourse;
import cn.ppsnav.content.model.vo.TcmCourseVO;
import cn.ppsnav.content.model.vo.UserProfileVO;
import cn.ppsnav.content.service.TcmCourseService;
import cn.ppsnav.content.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TcmCourseServiceImpl implements TcmCourseService {

    private final TcmCourseMapper tcmCourseMapper;
    private final UserProfileService userProfileService;

    @Override
    public List<TcmCourseVO> listForUserProfile(Long userId) {
        UserProfileVO profile = userProfileService.getUserProfile(userId);
        String constitution = profile.getSummary() == null ? null : profile.getSummary().getConstitution();
        String menstrualPhase = profile.getSummary() == null ? null : profile.getSummary().getMenstrualPhase();
        String sleepType = profile.getSummary() == null ? null : profile.getSummary().getSleepType();

        return tcmCourseMapper.selectList(new LambdaQueryWrapper<TcmCourse>()
                        .eq(TcmCourse::getStatus, 1)
                        .last("LIMIT 50"))
                .stream()
                .map(course -> toRankedVO(course, constitution, menstrualPhase, sleepType))
                .sorted(Comparator.comparing(TcmCourseRankedVO::score).reversed())
                .map(TcmCourseRankedVO::vo)
                .toList();
    }

    private TcmCourseRankedVO toRankedVO(TcmCourse course, String constitution, String menstrualPhase, String sleepType) {
        double score = 0.5;
        if (constitution != null && constitution.contains("阴虚")
                && containsAny(course.getTargetConstitution(), "阴虚", "滋阴", "体质")) {
            score += 0.35;
        }
        if (constitution != null && constitution.contains("阳虚")
                && containsAny(course.getTargetConstitution(), "阳虚", "温补", "保暖")) {
            score += 0.3;
        }
        if (constitution != null && constitution.contains("气虚")
                && containsAny(course.getTargetConstitution(), "气虚", "补气", "体质")) {
            score += 0.25;
        }
        if (menstrualPhase != null && menstrualPhase.contains("月经")
                && containsAny(course.getCourseCategory(), "menstrual", "constitution")) {
            score += 0.15;
        }
        if (sleepType != null && sleepType.contains("浅睡")
                && containsAny(course.getCourseCategory(), "sleep", "constitution")) {
            score += 0.15;
        }
        if (course.getTargetCyclePhase() != null) {
            score += 0.05;
        }
        if (course.getTargetSleepType() != null) {
            score += 0.05;
        }
        return new TcmCourseRankedVO(TcmCourseVO.from(course), score);
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null) {
            return false;
        }
        for (String keyword : keywords) {
            if (keyword != null && text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public TcmCourseVO getById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        TcmCourse course = tcmCourseMapper.selectById(id);
        if (course == null || course.getStatus() == null || course.getStatus() != 1) {
            throw new IllegalArgumentException("中医课程不存在或已下架，id=" + id);
        }
        return TcmCourseVO.from(course);
    }

    private record TcmCourseRankedVO(TcmCourseVO vo, double score) {}
}
