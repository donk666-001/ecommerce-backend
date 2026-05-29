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
@Schema(description = "经期记录修改返回")
public class MenstrualRecordUpdateVO {
    @Schema(description = "记录ID", example = "100")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-28")
    private LocalDate recordDate;
    @Schema(description = "月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期", example = "1")
    private Integer cyclePhase;
    @Schema(description = "身体状态列表")
    private List<BodyStatusItemVO> bodyStatuses;

    @Schema(description = "阶段文字")
    public String getCyclePhaseText() {
        return MenstrualCyclePhase.toText(cyclePhase);
    }

    @Data
    @Builder
    @Schema(description = "身体状态项")
    public static class BodyStatusItemVO {
        @Schema(description = "身体状态：1=疲惫 2=腹胀 3=情绪波动 4=腰酸 5=痛经 6=乏力", example = "1")
        private Integer bodyStatus;
        @Schema(description = "疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重", example = "1")
        private Integer painLevel;

        @Schema(description = "身体状态文字")
        public String getBodyStatusText() {
            return MenstrualBodyStatus.toText(bodyStatus);
        }

        @Schema(description = "疼痛程度文字")
        public String getPainLevelText() {
            return MenstrualPainLevel.toText(painLevel);
        }
    }
}
