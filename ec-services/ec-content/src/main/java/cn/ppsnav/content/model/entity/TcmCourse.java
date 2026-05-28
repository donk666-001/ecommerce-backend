package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 中医课程表。
 * 对应数据库表：tcm_course
 * 用于存储中医基础、体质调理、经期调理、节气养生和睡眠调理课程。
 */
@Data
@Entity
@Table(name = "tcm_course", indexes = {
        @Index(name = "idx_tc_course_code", columnList = "course_code"),
        @Index(name = "idx_tc_course_category", columnList = "course_category"),
        @Index(name = "idx_tc_course_level", columnList = "course_level"),
        @Index(name = "idx_tc_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_tc_course_code", columnNames = {"course_code"})
})
@TableName("tcm_course")
public class TcmCourse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 课程编码 */
    @Column(name = "course_code", nullable = false, length = 50)
    private String courseCode;

    /** 课程标题 */
    @Column(name = "course_title", nullable = false, length = 100)
    private String courseTitle;

    /** 课程副标题 */
    @Column(name = "course_subtitle", length = 200)
    private String courseSubtitle;

    /** 课程分类：tcm_basic/constitution/menstrual/solar_term/sleep/acupoint */
    @Column(name = "course_category", nullable = false, length = 30)
    private String courseCategory;

    /** 课程难度：beginner/intermediate/advanced */
    @Column(name = "course_level", nullable = false, length = 20)
    private String courseLevel;

    /** 封面图 */
    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    /** 课程简介 */
    @Lob
    @Column(name = "intro_text", columnDefinition = "TEXT")
    private String introText;

    /** 内容地址 */
    @Column(name = "content_url", length = 500)
    private String contentUrl;

    /** 时长（分钟） */
    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    /** 讲师姓名 */
    @Column(name = "teacher_name", length = 100)
    private String teacherName;

    /** 标签 JSON */
    @Lob
    @Column(name = "tag_json", columnDefinition = "TEXT")
    private String tagJson;

    /** 适用体质 */
    @Column(name = "target_constitution", length = 50)
    private String targetConstitution;

    /** 适用经期阶段 */
    @Column(name = "target_cycle_phase")
    private Integer targetCyclePhase;

    /** 适合睡眠类型 */
    @Column(name = "target_sleep_type", length = 50)
    private String targetSleepType;

    /** 状态：1启用 0禁用 */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
