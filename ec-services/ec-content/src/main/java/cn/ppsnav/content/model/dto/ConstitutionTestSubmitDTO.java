package cn.ppsnav.content.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "体质测试提交请求")
public class ConstitutionTestSubmitDTO {
    @Schema(description = "用户ID", example = "1")
    private Long userId;
    @Schema(description = "答案列表")
    private List<AnswerDTO> answers;

    @Data
    @Schema(description = "单题答案")
    public static class AnswerDTO {
        @Schema(description = "题号", example = "Q01")
        private String questionCode;
        @Schema(description = "选项编码", example = "D")
        private String optionCode;
    }
}
