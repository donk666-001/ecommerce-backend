package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.TcmCourse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "中医课程返回")
public class TcmCourseVO {
    @Schema(description = "课程ID", example = "1")
    private Long id;
    @Schema(description = "课程编码", example = "TC001")
    private String courseCode;
    @Schema(description = "课程标题", example = "中医体质调理入门")
    private String courseTitle;
    @Schema(description = "课程副标题", example = "认识体质，学会日常调理")
    private String courseSubtitle;
    @Schema(description = "课程分类", example = "constitution")
    private String courseCategory;
    @Schema(description = "课程难度", example = "beginner")
    private String courseLevel;
    @Schema(description = "封面图", example = "https://example.com/course-cover.jpg")
    private String coverUrl;
    @Schema(description = "课程简介")
    private String introText;
    @Schema(description = "内容地址", example = "https://example.com/course/1")
    private String contentUrl;
    @Schema(description = "时长（分钟）", example = "30")
    private Integer durationMinutes;
    @Schema(description = "讲师姓名", example = "张老师")
    private String teacherName;
    @Schema(description = "标签 JSON", example = "[\"中医\",\"体质\"]")
    private String tagJson;
    @Schema(description = "适用体质", example = "阴虚")
    private String targetConstitution;
    @Schema(description = "适用经期阶段", example = "4")
    private Integer targetCyclePhase;
    @Schema(description = "适合睡眠类型", example = "浅睡型")
    private String targetSleepType;
    @Schema(description = "状态", example = "1")
    private Integer status;

    public static TcmCourseVO from(TcmCourse e) {
        return TcmCourseVO.builder()
                .id(e.getId())
                .courseCode(e.getCourseCode())
                .courseTitle(e.getCourseTitle())
                .courseSubtitle(e.getCourseSubtitle())
                .courseCategory(e.getCourseCategory())
                .courseLevel(e.getCourseLevel())
                .coverUrl(e.getCoverUrl())
                .introText(e.getIntroText())
                .contentUrl(e.getContentUrl())
                .durationMinutes(e.getDurationMinutes())
                .teacherName(e.getTeacherName())
                .tagJson(e.getTagJson())
                .targetConstitution(e.getTargetConstitution())
                .targetCyclePhase(e.getTargetCyclePhase())
                .targetSleepType(e.getTargetSleepType())
                .status(e.getStatus())
                .build();
    }
}
