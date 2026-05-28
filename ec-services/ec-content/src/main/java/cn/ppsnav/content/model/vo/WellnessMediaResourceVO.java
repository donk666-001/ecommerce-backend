package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.WellnessMediaResource;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "养生智库媒体资源返回")
public class WellnessMediaResourceVO {
    @Schema(description = "资源ID", example = "1")
    private Long id;
    @Schema(description = "资源编码", example = "SM001")
    private String mediaCode;
    @Schema(description = "资源名称", example = "深度睡眠白噪音")
    private String mediaName;
    @Schema(description = "资源类型", example = "sleep_music")
    private String mediaType;
    @Schema(description = "资源分类", example = "助眠")
    private String mediaCategory;
    @Schema(description = "播放地址", example = "https://example.com/audio/sleep.mp3")
    private String mediaUrl;
    @Schema(description = "简介")
    private String description;
    @Schema(description = "状态", example = "1")
    private Integer status;

    public static WellnessMediaResourceVO from(WellnessMediaResource e) {
        return WellnessMediaResourceVO.builder()
                .id(e.getId())
                .mediaCode(e.getMediaCode())
                .mediaName(e.getMediaName())
                .mediaType(e.getMediaType())
                .mediaCategory(e.getMediaCategory())
                .mediaUrl(e.getMediaUrl())
                .description(e.getDescription())
                .status(e.getStatus())
                .build();
    }
}
