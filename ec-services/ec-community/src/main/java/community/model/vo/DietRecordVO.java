package community.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
@Schema(description = "饮食记录返回")
public class DietRecordVO {

    @Schema(description = "记录ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "记录日期", example = "2026-06-01")
    private LocalDate recordDate;

    @Schema(description = "餐次，1=早餐 2=晚餐", example = "1")
    private Integer mealType;

    @Schema(description = "餐次文字", example = "早餐")
    private String mealTypeText;

    @Schema(description = "内容", example = "燕麦粥、鸡蛋、苹果")
    private String content;

    @Schema(description = "饮食类型，1=清淡 2=均衡 3=少油 4=油腻", example = "2")
    private Integer dietType;

    @Schema(description = "饮食类型文字", example = "均衡")
    private String dietTypeText;

    @Schema(description = "卡路里", example = "420")
    private Integer calories;
}
