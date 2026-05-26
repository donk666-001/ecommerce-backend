package cn.ppsnav.consult.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 提交咨询评价请求
 */
@Data
@Schema(description = "提交咨询评价请求")
public class ReviewRequest {
    @NotNull
    @Min(1) @Max(5)
    @Schema(description = "评分 1-5", example = "5")
    private Integer rating;

    @Schema(description = "评价标签", example = "[\"专业负责\", \"回复及时\"]")
    private List<String> tags;

    @Schema(description = "评价内容", example = "医生很专业，解答详细")
    private String comment;
}
