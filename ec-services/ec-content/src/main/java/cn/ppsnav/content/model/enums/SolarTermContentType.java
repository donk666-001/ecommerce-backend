package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum SolarTermContentType {
    HEALTH(1, "养生建议"),
    DIET(2, "食疗推荐"),
    ROUTINE(3, "作息建议"),
    MOOD(4, "情绪调理");

    private final int code;
    private final String desc;

    SolarTermContentType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SolarTermContentType fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (SolarTermContentType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的节气内容类型：" + code);
    }

    public static String toText(Integer code) {
        SolarTermContentType type = fromCode(code);
        return type == null ? null : type.getDesc();
    }
}
