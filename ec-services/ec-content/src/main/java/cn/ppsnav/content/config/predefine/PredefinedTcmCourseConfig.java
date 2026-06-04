package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.TcmCourse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(6)
public class PredefinedTcmCourseConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(t) FROM TcmCourse t", Long.class).getSingleResult();
        if (count >= 5) {
            return;
        }

        List<TcmCourse> courses = List.of(
                create("TC001", "中医体质调理入门", "认识体质，学会日常调理", "tcm_basic", "beginner", "https://picsum.photos/800/600?random=122", "中医体质的基础认知与调理方法。", "https://example.com/course/1", 30, "张老师", "[\"中医\",\"体质\"]", null, null, null),
                create("TC002", "阴虚体质调理课", "滋阴润燥的日常方法", "constitution", "intermediate", "https://picsum.photos/800/600?random=182", "适合阴虚体质用户的饮食与作息建议。", "https://example.com/course/2", 35, "李老师", "[\"阴虚\",\"调理\"]", "阴虚", null, null),
                create("TC003", "经期养护课程", "经期舒缓与调理", "menstrual", "intermediate", "https://picsum.photos/800/600?random=192", "围绕经期不同阶段的养护建议。", "https://example.com/course/3", 40, "王老师", "[\"经期\",\"养护\"]", null, 1, null),
                create("TC004", "节气养生课程", "顺应四时调养身体", "solar_term", "beginner", "https://picsum.photos/800/600?random=172", "结合当前节气的养生思路与方法。", "https://example.com/course/4", 28, "陈老师", "[\"节气\",\"养生\"]", null, null, null),
                create("TC005", "睡眠调理与助眠课", "改善入睡与睡眠质量", "sleep", "advanced", "https://picsum.photos/800/600?random=162", "针对睡眠浅、入睡困难的中医调理课程。", "https://example.com/course/5", 45, "赵老师", "[\"睡眠\",\"助眠\"]", null, null, "浅睡型")
        );

        for (TcmCourse course : courses) {
            Long exist = entityManager.createQuery("SELECT COUNT(t) FROM TcmCourse t WHERE t.courseCode = :code", Long.class)
                    .setParameter("code", course.getCourseCode())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(course);
            }
        }
        entityManager.flush();
    }

    private TcmCourse create(String code, String title, String subtitle, String category, String level, String cover,
                             String introText, String contentUrl, Integer duration, String teacherName, String tagJson,
                             String targetConstitution, Integer targetCyclePhase, String targetSleepType) {
        TcmCourse course = new TcmCourse();
        course.setCourseCode(code);
        course.setCourseTitle(title);
        course.setCourseSubtitle(subtitle);
        course.setCourseCategory(category);
        course.setCourseLevel(level);
        course.setCoverUrl(cover);
        course.setIntroText(introText);
        course.setContentUrl(contentUrl);
        course.setDurationMinutes(duration);
        course.setTeacherName(teacherName);
        course.setTagJson(tagJson);
        course.setTargetConstitution(targetConstitution);
        course.setTargetCyclePhase(targetCyclePhase);
        course.setTargetSleepType(targetSleepType);
        course.setStatus(1);
        return course;
    }
}
