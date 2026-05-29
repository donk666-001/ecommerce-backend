package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "修改经期记录请求")
public class MenstrualRecordUpdateDTO {
    @Schema(description = "记录ID", example = "100")
    private Long id;
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "记录日期", example = "2026-05-28")
    private LocalDate recordDate;
    @Schema(description = "月经周期阶段：1=月经期 2=卵泡期 3=排卵期 4=黄体期", example = "1")
    private Integer cyclePhase;
    @Schema(description = "身体状态列表（月经期可选痛经；非月经期不可选痛经）")
    private List<MenstrualRecordCreateDTO.BodyStatusItemDTO> bodyStatuses;
}
