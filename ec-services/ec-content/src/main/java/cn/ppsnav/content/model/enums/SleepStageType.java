package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum SleepStageType {
    AWAKE("awake", "清醒"),
    CORE("core", "浅睡/核心睡眠"),
    DEEP("deep", "深睡"),
    REM("rem", "快速眼动睡眠");

    private final String code;
    private final String desc;

    SleepStageType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SleepStageType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (SleepStageType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的睡眠阶段：" + code);
    }

    public static String toText(String code) {
        SleepStageType type = fromCode(code);
        return type == null ? null : type.getDesc();
    }
}
