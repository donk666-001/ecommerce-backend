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
    private LocalDate date;
    private Boolean hasRecord;
    private Integer cyclePhase;
    private Integer bodyStatus;
    private Integer painLevel;
    private List<BodyStatusItemVO> bodyStatuses;
    private List<MenstrualHealthPlanVO> recommendations;

    @Schema(description = "阶段文字")
    public String getCyclePhaseText() {
        return MenstrualCyclePhase.toText(cyclePhase);
    }

    @Schema(description = "身体状态文字")
    public String getBodyStatusText() {
        return MenstrualBodyStatus.toText(bodyStatus);
    }

    @Schema(description = "疼痛程度文字")
    public String getPainLevelText() {
        return MenstrualPainLevel.toText(painLevel);
    }

    @Data
    @Builder
    public static class BodyStatusItemVO {
        private Integer bodyStatus;
        private Integer painLevel;

        public String getBodyStatusText() {
            return MenstrualBodyStatus.toText(bodyStatus);
        }

        public String getPainLevelText() {
            return MenstrualPainLevel.toText(painLevel);
        }
    }

    @Data
    @Builder
    public static class MenstrualHealthPlanVO {
        private Long id;
        private Integer cyclePhase;
        private String planName;
        private String planContent;
        private Integer sortOrder;
    }
}
