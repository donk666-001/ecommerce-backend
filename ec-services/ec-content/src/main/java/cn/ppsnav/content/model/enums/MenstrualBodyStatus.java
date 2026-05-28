package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum MenstrualBodyStatus {
    GOOD(1, "良好"),
    TIRED(2, "疲惫"),
    BLOATED(3, "腹胀"),
    MOOD_SWING(4, "情绪波动"),
    LOW_BACK_PAIN(5, "腰酸"),
    DYSMENORRHEA(6, "痛经"),
    FATIGUE(7, "乏力");

    private final int code;
    private final String desc;

    MenstrualBodyStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MenstrualBodyStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MenstrualBodyStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的身体状态：" + code);
    }

    public static String toText(Integer code) {
        MenstrualBodyStatus value = fromCode(code);
        return value == null ? null : value.getDesc();
    }
}
