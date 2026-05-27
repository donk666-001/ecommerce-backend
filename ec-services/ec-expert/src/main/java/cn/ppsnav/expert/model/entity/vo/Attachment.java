package cn.ppsnav.expert.model.entity.vo;

import lombok.Data;

/**
 * 资质附件信息（存入 expert_application.attachments JSON 数组）
 */
@Data
public class Attachment {

    /** 文件类型：id_card_front / license / degree 等，见 §10.3 */
    private String docType;
    /** MinIO objectKey（落库），展示时后端生成 presigned URL */
    private String url;
    /** 原始文件名 */
    private String fileName;
    /** 文件大小（字节） */
    private Long size;
}
