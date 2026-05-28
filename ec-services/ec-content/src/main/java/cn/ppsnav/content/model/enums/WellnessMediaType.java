package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum WellnessMediaType {
    SLEEP_MUSIC("sleep_music", "助眠音律"),
    MEDITATION_AUDIO("meditation_audio", "冥想引导音频");

    private final String code;
    private final String desc;

    WellnessMediaType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static WellnessMediaType fromCode(String code) {
        for (WellnessMediaType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的媒体类型：" + code);
    }
}
