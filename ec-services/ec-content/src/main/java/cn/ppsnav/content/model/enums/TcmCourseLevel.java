package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum TcmCourseLevel {
    BEGINNER("beginner", "入门"),
    INTERMEDIATE("intermediate", "进阶"),
    ADVANCED("advanced", "高级");

    private final String code;
    private final String desc;

    TcmCourseLevel(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static TcmCourseLevel fromCode(String code) {
        if (code == null) return null;
        for (TcmCourseLevel value : values()) {
            if (value.code.equalsIgnoreCase(code)) return value;
        }
        throw new IllegalArgumentException("不支持的中医课程难度：" + code);
    }
}
