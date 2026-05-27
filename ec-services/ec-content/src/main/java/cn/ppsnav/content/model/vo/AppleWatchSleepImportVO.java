package cn.ppsnav.content.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AppleWatchSleepImportVO {
    private Long importedCount;
    private Long userId;
}
