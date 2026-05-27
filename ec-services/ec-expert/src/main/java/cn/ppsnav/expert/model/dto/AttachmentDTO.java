package cn.ppsnav.expert.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 认证申请附件信息（前端提交）
 */
@Data
public class AttachmentDTO {

    @Schema(description = "文件类型标识", example = "id_card_front",
            allowableValues = {"id_card_front","id_card_back","medical_license",
                    "practice_cert","title_cert","nutrition_cert","rehab_cert","other_cert"})
    private String docType;

    @Schema(description = "MinIO objectKey（上传后由 /experts/apply/attachment 返回）",
            example = "expert-apply/42/uuid-身份证正面.jpg")
    private String objectKey;

    @Schema(description = "原始文件名", example = "身份证正面.jpg")
    private String fileName;

    @Schema(description = "文件大小（字节）", example = "204800")
    private Long size;
}
