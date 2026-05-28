package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum SleepQualityType {
    VERY_POOR(1, "很差"),
    POOR(2, "较差"),
    FAIR(3, "一般"),
    GOOD(4, "较好"),
    EXCELLENT(5, "很好");

    private final int code;
    private final String desc;

    SleepQualityType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SleepQualityType fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (SleepQualityType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的睡眠质量：" + code);
    }

    public static String toText(Integer code) {
        SleepQualityType value = fromCode(code);
        return value == null ? null : value.getDesc();
    }
}
