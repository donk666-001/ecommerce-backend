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
    private Long id;
    private Long userId;
    private LocalDate recordDate;
    private Integer cyclePhase;
    private List<BodyStatusItemVO> bodyStatuses;

    @Schema(description = "阶段文字")
    public String getCyclePhaseText() {
        return MenstrualCyclePhase.toText(cyclePhase);
    }

    @Data
    @Builder
    public static class BodyStatusItemVO {
        private Integer bodyStatus;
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
