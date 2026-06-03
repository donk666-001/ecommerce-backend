package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@Schema(description = "连续打卡里程碑返回")
public class CheckInMilestoneVO {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "当前连续打卡天数", example = "28")
    private Integer streakDays;

    @Schema(description = "已解锁里程碑数", example = "2")
    private Integer unlockedCount;

    @Schema(description = "总里程碑数", example = "4")
    private Integer totalCount;

    @Schema(description = "里程碑列表")
    private List<MilestoneVO> milestones;

    @Data
    @Builder
    public static class MilestoneVO {
        @Schema(description = "里程碑天数", example = "7")
        private Integer milestoneDays;

        @Schema(description = "里程碑名称", example = "初心")
        private String milestoneName;

        @Schema(description = "奖励类型", example = "badge")
        private String rewardType;

        @Schema(description = "奖励内容", example = "连续打卡7天徽章")
        private String rewardContent;

        @Schema(description = "是否已解锁")
        private Boolean unlocked;

        @Schema(description = "解锁日期", example = "2026-04-22")
        private LocalDate unlockedDate;

        @Schema(description = "距离解锁还差几天", example = "2")
        private Integer remainingDays;

        @Schema(description = "进度百分比", example = "93")
        private Integer progressPercent;
    }
}
