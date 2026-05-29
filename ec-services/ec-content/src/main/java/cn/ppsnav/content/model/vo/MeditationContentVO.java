package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.MeditationContent;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "冥想引导内容返回")
public class MeditationContentVO {
    @Schema(description = "内容ID", example = "1")
    private Long id;
    @Schema(description = "内容编码", example = "MC001")
    private String contentCode;
    @Schema(description = "内容标题", example = "睡前放松冥想")
    private String contentTitle;
    @Schema(description = "内容副标题", example = "10分钟帮助放松入睡")
    private String contentSubtitle;
    @Schema(description = "内容类型", example = "audio")
    private String contentType;
    @Schema(description = "内容分类", example = "sleep_relief")
    private String contentCategory;
    @Schema(description = "封面图", example = "https://example.com/cover.jpg")
    private String contentCover;
    @Schema(description = "音频地址", example = "https://example.com/audio.mp3")
    private String audioUrl;
    @Schema(description = "视频地址", example = "https://example.com/video.mp4")
    private String videoUrl;
    @Schema(description = "引导文案")
    private String scriptText;
    @Schema(description = "时长（分钟）", example = "10")
    private Integer durationMinutes;
    @Schema(description = "标签 JSON", example = "[\"冥想\",\"放松\"]")
    private String tagJson;
    @Schema(description = "适用体质", example = "阴虚")
    private String targetConstitution;
    @Schema(description = "适用经期阶段", example = "4")
    private Integer targetCyclePhase;
    @Schema(description = "适合睡眠类型", example = "浅睡型")
    private String targetSleepType;
    @Schema(description = "状态", example = "1")
    private Integer status;

    public static MeditationContentVO from(MeditationContent e) {
        return MeditationContentVO.builder()
                .id(e.getId())
                .contentCode(e.getContentCode())
                .contentTitle(e.getContentTitle())
                .contentSubtitle(e.getContentSubtitle())
                .contentType(e.getContentType())
                .contentCategory(e.getContentCategory())
                .contentCover(e.getContentCover())
                .audioUrl(e.getAudioUrl())
                .videoUrl(e.getVideoUrl())
                .scriptText(e.getScriptText())
                .durationMinutes(e.getDurationMinutes())
                .tagJson(e.getTagJson())
                .targetConstitution(e.getTargetConstitution())
                .targetCyclePhase(e.getTargetCyclePhase())
                .targetSleepType(e.getTargetSleepType())
                .status(e.getStatus())
                .build();
    }
}
