package cn.ppsnav.circle.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/** 当前节气信息 VO */
@Data
@Accessors(chain = true)
@Schema(description = "当前节气信息")
public class SolarTermVO {

    @Schema(description = "节气名称", example = "小满")
    private String name;

    @Schema(description = "节气日期（ISO 格式）", example = "2026-05-21")
    private String solarDate;

    @Schema(description = "服务器今日日期（ISO 格式）", example = "2026-05-25")
    private String today;

    @Schema(description = "banner 背景渐变起始色", example = "#F5EED3")
    private String gradientFrom;

    @Schema(description = "banner 背景渐变结束色", example = "#EDF5D3")
    private String gradientTo;

    @Schema(description = "副标题", example = "小满将至，万物盈实")
    private String tagline;

    @Schema(description = "节气养生描述")
    private String description;
}
