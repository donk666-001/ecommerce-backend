package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.enums.MenstrualBodyStatus;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.MenstrualPainLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "经期日详情返回")
public class MenstrualDayDetailVO {
    @Schema(description = "日期", example = "2026-05-28")
    private LocalDate date;
    @Schema(description = "是否有记录", example = "true")
    private Boolean hasRecord;
    @Schema(description = "月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期", example = "1")
    private Integer cyclePhase;
    @Schema(description = "阶段文字")
    public String getCyclePhaseText() {
        return MenstrualCyclePhase.toText(cyclePhase);
    }
    @Schema(description = "身体状态：1=疲惫 2=腹胀 3=情绪波动 4=腰酸 5=痛经 6=乏力", example = "1")
    private Integer bodyStatus;
    @Schema(description = "身体状态文字")
    public String getBodyStatusText() {
        return MenstrualBodyStatus.toText(bodyStatus);
    }
    @Schema(description = "疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重", example = "1")
    private Integer painLevel;
    @Schema(description = "疼痛程度文字")
    public String getPainLevelText() {
        return MenstrualPainLevel.toText(painLevel);
    }
    @Schema(description = "身体状态列表")
    private List<BodyStatusItemVO> bodyStatuses;
    @Schema(description = "养生建议列表")
    private List<MenstrualHealthPlanVO> recommendations;

    @Data
    @Builder
    public static class BodyStatusItemVO {
        @Schema(description = "身体状态：1=疲惫 2=腹胀 3=情绪波动 4=腰酸 5=痛经 6=乏力", example = "1")
        private Integer bodyStatus;
        @Schema(description = "身体状态文字")
        public String getBodyStatusText() {
            return MenstrualBodyStatus.toText(bodyStatus);
        }
        @Schema(description = "疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重", example = "1")
        private Integer painLevel;
        @Schema(description = "疼痛程度文字")
        public String getPainLevelText() {
            return MenstrualPainLevel.toText(painLevel);
        }
    }

    @Data
    @Builder
    public static class MenstrualHealthPlanVO {
        @Schema(description = "方案ID", example = "10")
        private Long id;
        @Schema(description = "月经周期阶段", example = "1")
        private Integer cyclePhase;
        @Schema(description = "方案名称", example = "经期保暖建议")
        private String planName;
        @Schema(description = "方案内容", example = "注意保暖，避免生冷刺激")
        private String planContent;
        @Schema(description = "排序", example = "1")
        private Integer sortOrder;
    }
}
