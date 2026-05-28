package cn.ppsnav.content.model.dto;

import cn.ppsnav.content.model.enums.MenstrualBodyStatus;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.MenstrualPainLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "新增经期记录请求")
public class MenstrualRecordCreateDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-28")
    private LocalDate recordDate;
    @Schema(description = "月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期", example = "1")
    private Integer cyclePhase;
    @Schema(description = "身体状态列表")
    private List<BodyStatusItemDTO> bodyStatuses;

    @Data
    @Schema(description = "身体状态项")
    public static class BodyStatusItemDTO {
        @Schema(description = "身体状态：1=良好 2=疲惫 3=腹胀 4=情绪波动 5=腰酸 6=痛经 7=乏力", example = "2")
        private Integer bodyStatus;
        @Schema(description = "疼痛程度：1=无痛 2=轻微 3=中等 4=较重 5=严重", example = "1")
        private Integer painLevel;
    }
}
