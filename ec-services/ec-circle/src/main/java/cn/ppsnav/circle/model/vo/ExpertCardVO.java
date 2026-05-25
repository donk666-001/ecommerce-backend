package cn.ppsnav.circle.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 推荐专家卡片 VO（返回给前端）
 */
@Data
@Accessors(chain = true)
@Schema(description = "推荐专家卡片")
public class ExpertCardVO {

    @Schema(description = "专家 ID", example = "101")
    private Long id;

    @Schema(description = "姓名", example = "张景行")
    private String name;

    @Schema(description = "头像完整 URL", example = "http://192.168.1.100:9000/mingyi-public/avatars/101.png")
    private String avatar;

    @Schema(description = "职称", example = "执业医师")
    private String roleLabel;

    @Schema(description = "短简介，≤30 中文字", example = "三十年中医临床经验，擅长养心安神")
    private String bioShort;
}
