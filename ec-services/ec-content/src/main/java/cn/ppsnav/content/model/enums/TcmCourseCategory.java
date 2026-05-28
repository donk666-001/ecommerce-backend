package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum TcmCourseCategory {
    TCM_BASIC("tcm_basic", "中医基础"),
    CONSTITUTION("constitution", "体质调理"),
    MENSTRUAL("menstrual", "经期调理"),
    SOLAR_TERM("solar_term", "节气养生"),
    SLEEP("sleep", "睡眠调理"),
    ACUPOINT("acupoint", "穴位调理");

    private final String code;
    private final String desc;

    TcmCourseCategory(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static TcmCourseCategory fromCode(String code) {
        if (code == null) return null;
        for (TcmCourseCategory value : values()) {
            if (value.code.equalsIgnoreCase(code)) return value;
        }
        throw new IllegalArgumentException("不支持的中医课程分类：" + code);
    }
}
