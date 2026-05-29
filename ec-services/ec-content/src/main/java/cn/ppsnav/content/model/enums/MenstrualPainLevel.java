package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum MenstrualPainLevel {
    NONE(1, "无痛"),
    MILD(2, "轻微"),
    MODERATE(3, "中等"),
    SEVERE(4, "较重"),
    EXTREME(5, "严重");

    private final int code;
    private final String desc;

    MenstrualPainLevel(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MenstrualPainLevel fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MenstrualPainLevel value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的疼痛程度：" + code);
    }

    public static String toText(Integer code) {
        MenstrualPainLevel value = fromCode(code);
        return value == null ? null : value.getDesc();
    }
}
