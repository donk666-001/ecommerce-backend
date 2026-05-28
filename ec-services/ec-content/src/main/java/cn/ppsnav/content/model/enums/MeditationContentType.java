package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum MeditationContentType {
    AUDIO("audio", "音频"),
    VIDEO("video", "视频"),
    TEXT("text", "文本"),
    MIXED("mixed", "混合");

    private final String code;
    private final String desc;

    MeditationContentType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MeditationContentType fromCode(String code) {
        if (code == null) return null;
        for (MeditationContentType value : values()) {
            if (value.code.equalsIgnoreCase(code)) return value;
        }
        throw new IllegalArgumentException("不支持的冥想内容类型：" + code);
    }
}
